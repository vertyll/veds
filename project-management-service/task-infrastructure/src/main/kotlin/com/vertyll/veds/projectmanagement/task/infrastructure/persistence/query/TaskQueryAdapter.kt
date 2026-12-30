package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.application.dto.OpenTask
import com.vertyll.veds.projectmanagement.task.application.dto.TaskCategoryView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskCommentResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskLinkView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskListItemResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskReferenceView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskStatusView
import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogEntryResponse
import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogPage
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskQueryPort
import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.TaskLinkType
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskReader
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSearchCriteria
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSortField
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSortOrder
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogVisibility
import com.vertyll.veds.projectmanagement.task.domain.repository.ProjectDirectoryRepository
import com.vertyll.veds.shared.web.paging.Keyset
import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.sharedpaging.PageResult
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.TypedQuery
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

private const val TASK_ID_PARAM = "taskId"
private const val READER_ID_PARAM = "readerId"
private const val USER_ID_PARAM = "userId"
private const val PROJECT_IDS_PARAM = "projectIds"
private const val OPEN_TASKS_OF_USER = ":userId MEMBER OF t.assigneeIds AND t.isActive = TRUE AND t.completedAt IS NULL"

/**
 * Reads the task module's own tables only. The names of statuses, categories and people belong to
 * the project module, so they are asked for through the task module's ports, once per page.
 */
@Component
internal class TaskQueryAdapter(
    private val projectDirectory: ProjectDirectoryRepository,
    private val people: TaskPeopleReader,
) : TaskQueryPort {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    override fun searchTasks(
        criteria: TaskSearchCriteria,
        pageRequest: PageRequest,
        language: LanguageTag,
    ): PageResult<TaskListItemResponse> {
        val where =
            """
            WHERE t.projectId = :projectId
            AND (:onlyActive = FALSE OR t.isActive = TRUE)
            AND (:statusId IS NULL OR t.statusId = :statusId)
            AND (:priority IS NULL OR t.priority = :priority)
            AND (:categoryId IS NULL OR :categoryId MEMBER OF t.categoryIds)
            AND (:assigneeId IS NULL OR :assigneeId MEMBER OF t.assigneeIds)
            AND (:type IS NULL OR t.type = :type)
            AND (:epicId IS NULL OR t.epicId = :epicId)
            AND (:sprintId IS NULL OR t.sprintId = :sprintId)
            AND (:unplanned = FALSE OR t.sprintId IS NULL)
            AND (t.completedAt IS NULL OR t.completedAt >= :completedSince)
            AND $READABLE_TASK
            AND (
                :searchTerm IS NULL
                OR LOWER(t.name) LIKE LOWER(CONCAT('%', CAST(:searchTerm AS string), '%'))
                OR LOWER(COALESCE(t.description, '')) LIKE
                   LOWER(CONCAT('%', CAST(:searchTerm AS string), '%'))
                OR CAST(t.number AS string) = CAST(:searchTerm AS string)
                OR CONCAT('#', CAST(t.number AS string)) LIKE CONCAT(CAST(:searchTerm AS string), '%')
            )
            """.trimIndent()

        val order =
            Keyset(
                criteria.sort.ifEmpty { NEWEST_FIRST }.map { it.toField() } + Keyset.Field(name = "number", expression = "t.number"),
            )
        val count = {
            entityManager
                .createQuery("SELECT COUNT(t) FROM TaskJpaEntity t $where", Long::class.javaObjectType)
                .applyCriteria(criteria)
                .singleResult
        }
        val page =
            PageResult.read(pageRequest, count, order::keysOf) { place, limit ->
                val query =
                    entityManager
                        .createQuery(
                            """
                            SELECT t.id, t.projectId, t.number, t.name, t.priority, t.statusId,
                                   t.workedMinutes, t.createdAt, t.updatedAt, t.version,
                                   (SELECT COUNT(c) FROM TaskCommentJpaEntity c WHERE c.taskId = t.id AND $READABLE_COMMENT),
                                   t.type, t.epicId, t.sprintId, t.storyPoints, t.estimateMinutes, t.dueDate, t.completedAt,
                                   ${order.columns}
                            FROM TaskJpaEntity t
                            $where AND ${order.isBeyond(place)}
                            ORDER BY ${order.orderFrom(place)}
                            """.trimIndent(),
                            Array<Any>::class.java,
                        ).applyCriteria(criteria)
                        .setParameter("seesTeamComments", criteria.reader.seesTeamComments)
                order.read(query, place, limit)
            }

        val rows = page.content
        val taskIds = rows.map { it[0] as UUID }
        val categoriesByTask = categoriesFor(taskIds, criteria.projectId, language)
        val assigneesByTask = people.assigneesFor(taskIds)
        val epics = findReferences(rows.mapNotNull { it[12] as UUID? }.toSet(), criteria.reader).associateBy { it.id }
        val statuses = projectDirectory.findStatuses(criteria.projectId).associateBy { it.statusId }

        return page.map { r ->
            val id = r[0] as UUID
            TaskListItemResponse(
                id = id,
                project = ObjectReference(r[1] as UUID),
                number = r[2] as Int,
                name = r[3] as String,
                priority = r[4] as TaskPriority,
                type = r[11] as TaskType,
                epic = (r[12] as UUID?)?.let { epics[it] },
                sprint = ObjectReference.ofNullable(r[LISTED_SPRINT_ID] as UUID?),
                storyPoints = r[14] as Int?,
                estimatedDuration = (r[LISTED_ESTIMATED_MINUTES] as Int?)?.let { Duration.ofMinutes(it.toLong()) },
                dueDate = r[16] as LocalDate?,
                status = (r[5] as UUID?)?.let { statuses[it] }?.let { TaskStatusView.from(it, language) },
                categories = categoriesByTask[id].orEmpty(),
                assignees = assigneesByTask[id].orEmpty(),
                completedAt = r[17] as Instant?,
                commentCount = (r[10] as Long).toInt(),
                workedDuration = Duration.ofMinutes((r[LISTED_WORKED_MINUTES] as Int).toLong()),
                createdAt = r[7] as Instant,
                updatedAt = r[8] as Instant,
                version = r[9] as Long?,
            )
        }
    }

    override fun findReferences(
        taskIds: Collection<UUID>,
        reader: TaskReader,
    ): List<TaskReferenceView> {
        if (taskIds.isEmpty()) return emptyList()

        return entityManager
            .createQuery(
                """
                SELECT t.id, t.number, t.name, t.type, t.completedAt
                FROM TaskJpaEntity t
                WHERE t.id IN (:taskIds) AND $READABLE_TASK
                """.trimIndent(),
                Array<Any>::class.java,
            ).setParameter("taskIds", taskIds)
            .readBy(reader)
            .resultList
            .map { it.toReference() }
    }

    override fun findLinks(
        taskId: UUID,
        reader: TaskReader,
    ): List<TaskLinkView> =
        entityManager
            .createQuery(
                """
                SELECT t.id, t.number, t.name, t.type, t.completedAt, l.id, l.type, l.sourceId
                FROM TaskLinkJpaEntity l
                JOIN TaskJpaEntity t ON t.id = CASE WHEN l.sourceId = :taskId THEN l.targetId ELSE l.sourceId END
                WHERE (l.sourceId = :taskId OR l.targetId = :taskId) AND t.isActive = TRUE AND $READABLE_TASK
                ORDER BY l.type, l.createdAt
                """.trimIndent(),
                Array<Any>::class.java,
            ).setParameter(TASK_ID_PARAM, taskId)
            .readBy(reader)
            .resultList
            .map { r ->
                TaskLinkView(
                    id = r[5] as UUID,
                    type = r[6] as TaskLinkType,
                    outward = r[7] as UUID == taskId,
                    task = r.toReference(),
                )
            }

    override fun findProjectsWithOpenTasksOf(userId: UUID): Set<UUID> =
        entityManager
            .createQuery("SELECT DISTINCT t.projectId FROM TaskJpaEntity t WHERE $OPEN_TASKS_OF_USER", UUID::class.java)
            .setParameter(USER_ID_PARAM, userId)
            .resultList
            .toSet()

    override fun findOpenTasksOf(
        userId: UUID,
        projectIds: Set<UUID>,
        pageRequest: PageRequest,
    ): PageResult<OpenTask> {
        val where = "$OPEN_TASKS_OF_USER AND t.projectId IN :projectIds"
        val count = {
            entityManager
                .createQuery("SELECT COUNT(t) FROM TaskJpaEntity t WHERE $where", Long::class.javaObjectType)
                .setParameter(USER_ID_PARAM, userId)
                .setParameter(PROJECT_IDS_PARAM, projectIds)
                .singleResult
        }
        return PageResult
            .read(pageRequest, count, DUE_FIRST::keysOf) { place, limit ->
                val query =
                    entityManager
                        .createQuery(
                            """
                            SELECT $REPORTED_TASK_COLUMNS, ${DUE_FIRST.columns}
                            FROM TaskJpaEntity t
                            WHERE $where AND ${DUE_FIRST.isBeyond(place)}
                            ORDER BY ${DUE_FIRST.orderFrom(place)}
                            """.trimIndent(),
                            Array<Any>::class.java,
                        ).setParameter(USER_ID_PARAM, userId)
                        .setParameter(PROJECT_IDS_PARAM, projectIds)
                DUE_FIRST.read(query, place, limit)
            }.map { OpenTask(it[REPORTED_TASK_PROJECT_ID] as UUID, it.toReportedTask(assignees = emptyList())) }
    }

    override fun findComments(
        taskId: UUID,
        reader: TaskReader,
    ): List<TaskCommentResponse> {
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT c.id, c.taskId, c.authorId, c.content, c.createdAt, c.updatedAt, c.version, c.visibility
                    FROM TaskCommentJpaEntity c
                    WHERE c.taskId = :taskId AND $READABLE_COMMENT
                    ORDER BY c.createdAt
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).setParameter(TASK_ID_PARAM, taskId)
                .setParameter("seesTeamComments", reader.seesTeamComments)
                .setParameter(READER_ID_PARAM, reader.userId)
                .resultList

        val attachments = attachmentsFor(rows.map { it[COMMENT_ID] as UUID })
        val authors = people.peopleOf(rows.map { it[COMMENT_AUTHOR_ID] as UUID })

        return rows.map { r ->
            val id = r[COMMENT_ID] as UUID
            TaskCommentResponse(
                id = id,
                task = ObjectReference(r[COMMENT_TASK_ID] as UUID),
                author = authors.getValue(r[COMMENT_AUTHOR_ID] as UUID),
                content = r[COMMENT_CONTENT] as String,
                attachments = attachments[id].orEmpty().map(::ObjectReference),
                visibility = r[COMMENT_VISIBILITY] as CommentVisibility,
                createdAt = r[COMMENT_CREATED_AT] as Instant,
                updatedAt = r[COMMENT_UPDATED_AT] as Instant,
                version = r[COMMENT_VERSION] as Long?,
            )
        }
    }

    override fun findWorkLog(
        taskId: UUID,
        readerId: UUID,
        readsHidden: Boolean,
        visibility: WorkLogVisibility,
        pageRequest: PageRequest,
    ): WorkLogPage {
        val chosen =
            when (visibility) {
                WorkLogVisibility.ALL -> ""
                WorkLogVisibility.HIDDEN -> "AND e.hidden = TRUE"
                WorkLogVisibility.VISIBLE -> "AND e.hidden = FALSE"
            }
        val entries =
            """
            FROM WorkLogEntryJpaEntity e
            WHERE e.taskId = :taskId AND (:readsHidden = TRUE OR e.hidden = FALSE OR e.authorId = :readerId) $chosen
            """.trimIndent()

        fun <T> TypedQuery<T>.bind(): TypedQuery<T> =
            setParameter(TASK_ID_PARAM, taskId)
                .setParameter("readsHidden", readsHidden)
                .setParameter(READER_ID_PARAM, readerId)

        val (total, totalMinutes) =
            entityManager
                .createQuery("SELECT COUNT(e), COALESCE(SUM(e.minutes), 0) $entries", Array<Any>::class.java)
                .bind()
                .singleResult
                .map { it as Long }

        val page =
            PageResult.read(pageRequest, { total }, NEWEST_WORK_FIRST::keysOf) { place, limit ->
                val query =
                    entityManager
                        .createQuery(
                            """
                            SELECT e.id, e.taskId, e.authorId, e.minutes, e.workDate, e.description,
                                   e.createdAt, e.updatedAt, e.version, e.hidden, ${NEWEST_WORK_FIRST.columns}
                            $entries AND ${NEWEST_WORK_FIRST.isBeyond(place)}
                            ORDER BY ${NEWEST_WORK_FIRST.orderFrom(place)}
                            """.trimIndent(),
                            Array<Any>::class.java,
                        ).bind()
                NEWEST_WORK_FIRST.read(query, place, limit)
            }

        val authors = people.peopleOf(page.content.map { it[WORK_LOG_AUTHOR_ID] as UUID })
        return WorkLogPage(
            entries =
                page.map { r ->
                    WorkLogEntryResponse(
                        id = r[WORK_LOG_ID] as UUID,
                        task = ObjectReference(r[WORK_LOG_TASK_ID] as UUID),
                        author = authors.getValue(r[WORK_LOG_AUTHOR_ID] as UUID),
                        duration = Duration.ofMinutes((r[WORK_LOG_MINUTES] as Int).toLong()),
                        workDate = r[WORK_LOG_WORK_DATE] as LocalDate,
                        description = r[WORK_LOG_DESCRIPTION] as String?,
                        hidden = r[WORK_LOG_HIDDEN] as Boolean,
                        createdAt = r[WORK_LOG_CREATED_AT] as Instant,
                        updatedAt = r[WORK_LOG_UPDATED_AT] as Instant,
                        version = r[WORK_LOG_VERSION] as Long?,
                    )
                },
            totalDuration = Duration.ofMinutes(totalMinutes),
        )
    }

    private fun categoriesFor(
        taskIds: List<UUID>,
        projectId: UUID,
        language: LanguageTag,
    ): Map<UUID, List<TaskCategoryView>> {
        if (taskIds.isEmpty()) return emptyMap()

        val links =
            entityManager
                .createNativeQuery("SELECT task_id, category_id FROM task_category WHERE task_id IN (:ids)")
                .setParameter("ids", taskIds)
                .resultList
                .map { it as Array<*> }

        val categories = projectDirectory.findCategories(projectId).associateBy { it.categoryId }

        return links
            .groupBy { it[0] as UUID }
            .mapValues { (_, rows) ->
                rows.mapNotNull { row ->
                    categories[row[1] as UUID]?.let { TaskCategoryView.from(it, language) }
                }
            }
    }

    private fun attachmentsFor(commentIds: List<UUID>): Map<UUID, Set<UUID>> {
        if (commentIds.isEmpty()) return emptyMap()

        val rows =
            entityManager
                .createNativeQuery(
                    "SELECT comment_id, attachment_id FROM task_comment_attachment WHERE comment_id IN (:ids)",
                ).setParameter("ids", commentIds)
                .resultList
                .map { it as Array<*> }

        return rows.groupBy { it[0] as UUID }.mapValues { (_, g) -> g.map { it[1] as UUID }.toSet() }
    }

    private fun <T> TypedQuery<T>.applyCriteria(criteria: TaskSearchCriteria) =
        setParameter("projectId", criteria.projectId)
            .setParameter("onlyActive", criteria.onlyActive)
            .setParameter("statusId", criteria.statusId)
            .setParameter("priority", criteria.priority)
            .setParameter("categoryId", criteria.categoryId)
            .setParameter("assigneeId", criteria.assigneeId)
            .setParameter("searchTerm", criteria.searchTerm)
            .setParameter("type", criteria.type)
            .setParameter("epicId", criteria.epicId)
            .setParameter("sprintId", criteria.sprintId)
            .setParameter("unplanned", criteria.unplanned)
            .setParameter("completedSince", criteria.completedSince ?: Instant.EPOCH)
            .readBy(criteria.reader)

    private fun TaskSortOrder.toField(): Keyset.Field =
        when (field) {
            TaskSortField.CREATED_AT -> {
                Keyset.Field(name = "createdAt", expression = "t.createdAt", descending = descending)
            }

            TaskSortField.UPDATED_AT -> {
                Keyset.Field(name = "updatedAt", expression = "t.updatedAt", descending = descending)
            }

            TaskSortField.PRIORITY -> {
                Keyset.Field(name = "priority", expression = PRIORITY_RANK, descending = descending)
            }

            TaskSortField.NAME -> {
                Keyset.Field(name = "name", expression = "t.name", descending = descending)
            }

            TaskSortField.RANK -> {
                Keyset.Field(name = "rank", expression = "t.rank", descending = descending)
            }

            TaskSortField.DUE_DATE -> {
                Keyset.Field(
                    name = DUE_DATE,
                    expression = if (descending) DUE_OR_FIRST_DAY else DUE_OR_LAST_DAY,
                    descending = descending,
                )
            }
        }

    private companion object {
        private val NEWEST_FIRST = listOf(TaskSortOrder(TaskSortField.CREATED_AT, descending = true))
        private const val PRIORITY_RANK = "CASE t.priority WHEN 'LOW' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END"
        private const val DUE_DATE = "dueDate"

        // A task without a due date comes after the others either way, and a cursor cannot point next to a null.
        private const val DUE_OR_LAST_DAY = "COALESCE(t.dueDate, LOCAL DATE 9999-12-31)"
        private const val DUE_OR_FIRST_DAY = "COALESCE(t.dueDate, LOCAL DATE 0001-01-01)"
        private val DUE_FIRST =
            Keyset(
                Keyset.Field(name = DUE_DATE, expression = DUE_OR_LAST_DAY),
                Keyset.Field(name = "createdAt", expression = "t.createdAt"),
                Keyset.Field(name = "id", expression = "t.id"),
            )
        private const val LISTED_WORKED_MINUTES = 6
        private const val LISTED_SPRINT_ID = 13
        private const val LISTED_ESTIMATED_MINUTES = 15

        private const val COMMENT_ID = 0
        private const val COMMENT_TASK_ID = 1
        private const val COMMENT_AUTHOR_ID = 2
        private const val COMMENT_CONTENT = 3
        private const val COMMENT_CREATED_AT = 4
        private const val COMMENT_UPDATED_AT = 5
        private const val COMMENT_VERSION = 6
        private const val COMMENT_VISIBILITY = 7

        private const val READABLE_COMMENT =
            "(c.visibility = 'PROJECT' OR :seesTeamComments = TRUE OR c.authorId = :readerId)"

        private const val WORK_LOG_ID = 0
        private const val WORK_LOG_TASK_ID = 1
        private const val WORK_LOG_AUTHOR_ID = 2
        private const val WORK_LOG_MINUTES = 3
        private const val WORK_LOG_WORK_DATE = 4
        private const val WORK_LOG_DESCRIPTION = 5
        private const val WORK_LOG_CREATED_AT = 6
        private const val WORK_LOG_UPDATED_AT = 7
        private const val WORK_LOG_VERSION = 8
        private const val WORK_LOG_HIDDEN = 9
    }
}
