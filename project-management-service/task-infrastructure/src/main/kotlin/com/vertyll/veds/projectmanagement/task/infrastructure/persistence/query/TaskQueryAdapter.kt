package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.task.application.dto.TaskCategoryView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskCommentResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskListItemResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskUserView
import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogEntryResponse
import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogPageResponse
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskQueryPort
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.PageResult
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSearchCriteria
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSortField
import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogVisibility
import com.vertyll.veds.projectmanagement.task.domain.repository.ProjectDirectoryRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.UserDirectoryRepository
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.TypedQuery
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

private const val TASK_ID_PARAM = "taskId"
private const val READER_ID_PARAM = "readerId"

/**
 * Reads the task module's own tables only. The names of statuses, categories and people belong to
 * the project module, so they are asked for through the task module's ports, once per page.
 */
@Component
internal class TaskQueryAdapter(
    private val projectDirectory: ProjectDirectoryRepository,
    private val userDirectory: UserDirectoryRepository,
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
            AND (
                :searchTerm IS NULL
                OR LOWER(t.name) LIKE LOWER(CONCAT('%', CAST(:searchTerm AS string), '%'))
                OR LOWER(COALESCE(t.description, '')) LIKE
                   LOWER(CONCAT('%', CAST(:searchTerm AS string), '%'))
            )
            """.trimIndent()

        val order =
            when (criteria.sortBy) {
                TaskSortField.CREATED_AT -> "t.createdAt"
                TaskSortField.UPDATED_AT -> "t.updatedAt"
                TaskSortField.PRIORITY -> "t.priority"
                TaskSortField.NAME -> "t.name"
            } + if (criteria.sortDescending) " DESC" else " ASC"

        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT t.id, t.projectId, t.number, t.name, t.priority, t.statusId,
                           t.workedMinutes, t.createdAt, t.updatedAt, t.version,
                           (SELECT COUNT(c) FROM TaskCommentJpaEntity c WHERE c.taskId = t.id)
                    FROM TaskJpaEntity t
                    $where
                    ORDER BY $order
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).applyCriteria(criteria)
                .setFirstResult(pageRequest.offset.toInt())
                .setMaxResults(pageRequest.size)
                .resultList

        val total =
            entityManager
                .createQuery("SELECT COUNT(t) FROM TaskJpaEntity t $where", Long::class.javaObjectType)
                .applyCriteria(criteria)
                .singleResult

        val taskIds = rows.map { it[0] as UUID }
        val categoriesByTask = categoriesFor(taskIds, criteria.projectId, language)
        val assigneesByTask = assigneesFor(taskIds)
        val statuses = projectDirectory.findStatuses(criteria.projectId).associateBy { it.statusId }

        return PageResult(
            content =
                rows.map { r ->
                    val id = r[0] as UUID
                    val statusId = r[5] as UUID?
                    val status = statusId?.let { statuses[it] }
                    TaskListItemResponse(
                        id = id,
                        projectId = r[1] as UUID,
                        number = r[2] as Int,
                        name = r[3] as String,
                        priority = r[4] as TaskPriority,
                        statusId = statusId,
                        statusName = status?.resolve(language)?.name,
                        statusColor = status?.color,
                        categories = categoriesByTask[id].orEmpty(),
                        assignees = assigneesByTask[id].orEmpty(),
                        commentCount = (r[10] as Long).toInt(),
                        workedMinutes = r[6] as Int,
                        createdAt = r[7] as Instant,
                        updatedAt = r[8] as Instant,
                        version = r[9] as Long?,
                    )
                },
            page = pageRequest.page,
            size = pageRequest.size,
            totalElements = total,
        )
    }

    override fun findComments(taskId: UUID): List<TaskCommentResponse> {
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT c.id, c.taskId, c.authorId, c.content, c.createdAt, c.updatedAt, c.version
                    FROM TaskCommentJpaEntity c
                    WHERE c.taskId = :taskId
                    ORDER BY c.createdAt
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).setParameter(TASK_ID_PARAM, taskId)
                .resultList

        val attachments = attachmentsFor(rows.map { it[COMMENT_ID] as UUID })
        val authors = peopleOf(rows.map { it[COMMENT_AUTHOR_ID] as UUID })

        return rows.map { r ->
            val id = r[COMMENT_ID] as UUID
            TaskCommentResponse(
                id = id,
                taskId = r[COMMENT_TASK_ID] as UUID,
                author = authors.getValue(r[COMMENT_AUTHOR_ID] as UUID),
                content = r[COMMENT_CONTENT] as String,
                attachmentIds = attachments[id].orEmpty(),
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
    ): WorkLogPageResponse {
        val readableByCaller =
            if (readsHidden) "" else "AND (e.hidden = FALSE OR e.authorId = :readerId)"
        val chosen =
            when (visibility) {
                WorkLogVisibility.ALL -> ""
                WorkLogVisibility.HIDDEN -> "AND e.hidden = TRUE"
                WorkLogVisibility.VISIBLE -> "AND e.hidden = FALSE"
            }

        val total =
            entityManager
                .createQuery(
                    """
                    SELECT COUNT(e) FROM WorkLogEntryJpaEntity e
                    WHERE e.taskId = :taskId $readableByCaller $chosen
                    """.trimIndent(),
                    Long::class.javaObjectType,
                ).setParameter(TASK_ID_PARAM, taskId)
                .also { if (!readsHidden) it.setParameter(READER_ID_PARAM, readerId) }
                .singleResult

        val totalMinutes =
            entityManager
                .createQuery(
                    """
                    SELECT COALESCE(SUM(e.minutes), 0) FROM WorkLogEntryJpaEntity e
                    WHERE e.taskId = :taskId $readableByCaller $chosen
                    """.trimIndent(),
                    Long::class.javaObjectType,
                ).setParameter(TASK_ID_PARAM, taskId)
                .also { if (!readsHidden) it.setParameter(READER_ID_PARAM, readerId) }
                .singleResult
                .toInt()

        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT e.id, e.taskId, e.authorId, e.minutes, e.workedOn, e.description,
                           e.createdAt, e.updatedAt, e.version, e.hidden
                    FROM WorkLogEntryJpaEntity e
                    WHERE e.taskId = :taskId $readableByCaller $chosen
                    ORDER BY e.workedOn DESC, e.createdAt DESC
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).setParameter(TASK_ID_PARAM, taskId)
                .also { if (!readsHidden) it.setParameter(READER_ID_PARAM, readerId) }
                .setFirstResult(pageRequest.page * pageRequest.size)
                .setMaxResults(pageRequest.size)
                .resultList

        val authors = peopleOf(rows.map { it[WORK_LOG_AUTHOR_ID] as UUID })
        val content =
            rows.map { r ->
                WorkLogEntryResponse(
                    id = r[WORK_LOG_ID] as UUID,
                    taskId = r[WORK_LOG_TASK_ID] as UUID,
                    author = authors.getValue(r[WORK_LOG_AUTHOR_ID] as UUID),
                    minutes = r[WORK_LOG_MINUTES] as Int,
                    workedOn = r[WORK_LOG_WORKED_ON] as LocalDate,
                    description = r[WORK_LOG_DESCRIPTION] as String?,
                    hidden = r[WORK_LOG_HIDDEN] as Boolean,
                    createdAt = r[WORK_LOG_CREATED_AT] as Instant,
                    updatedAt = r[WORK_LOG_UPDATED_AT] as Instant,
                    version = r[WORK_LOG_VERSION] as Long?,
                )
            }

        return WorkLogPageResponse(
            content = content,
            page = pageRequest.page,
            size = pageRequest.size,
            totalElements = total,
            totalMinutes = totalMinutes,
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
                    val categoryId = row[1] as UUID
                    categories[categoryId]?.let { category ->
                        val label = category.resolve(language)
                        TaskCategoryView(
                            id = categoryId,
                            name = label.name,
                            nameLanguage = label.language,
                            color = category.color,
                        )
                    }
                }
            }
    }

    private fun assigneesFor(taskIds: List<UUID>): Map<UUID, List<TaskUserView>> {
        if (taskIds.isEmpty()) return emptyMap()

        val links =
            entityManager
                .createNativeQuery("SELECT task_id, user_id FROM task_assignee WHERE task_id IN (:ids)")
                .setParameter("ids", taskIds)
                .resultList
                .map { it as Array<*> }

        val people = peopleOf(links.map { it[1] as UUID })

        return links
            .groupBy { it[0] as UUID }
            .mapValues { (_, rows) -> rows.map { people.getValue(it[1] as UUID) } }
    }

    private fun peopleOf(userIds: Collection<UUID>): Map<UUID, TaskUserView> {
        val distinctIds = userIds.toSet()
        if (distinctIds.isEmpty()) return emptyMap()

        val known = userDirectory.findAllByIds(distinctIds).associateBy { it.userId }
        // Someone the directory does not know yet is shown by id: their account's event may still be on its way.
        return distinctIds.associateWith { userId ->
            TaskUserView(
                id = userId,
                displayName = known[userId]?.displayName ?: userId.toString(),
                avatarFileId = known[userId]?.avatarFileId,
            )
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

    private companion object {
        private const val COMMENT_ID = 0
        private const val COMMENT_TASK_ID = 1
        private const val COMMENT_AUTHOR_ID = 2
        private const val COMMENT_CONTENT = 3
        private const val COMMENT_CREATED_AT = 4
        private const val COMMENT_UPDATED_AT = 5
        private const val COMMENT_VERSION = 6

        private const val WORK_LOG_ID = 0
        private const val WORK_LOG_TASK_ID = 1
        private const val WORK_LOG_AUTHOR_ID = 2
        private const val WORK_LOG_MINUTES = 3
        private const val WORK_LOG_WORKED_ON = 4
        private const val WORK_LOG_DESCRIPTION = 5
        private const val WORK_LOG_CREATED_AT = 6
        private const val WORK_LOG_UPDATED_AT = 7
        private const val WORK_LOG_VERSION = 8
        private const val WORK_LOG_HIDDEN = 9
    }
}
