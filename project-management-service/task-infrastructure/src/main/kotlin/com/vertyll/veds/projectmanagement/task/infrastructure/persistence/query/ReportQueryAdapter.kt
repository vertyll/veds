package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.application.dto.PersonDay
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectTimeFilter
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectWorkLogEntry
import com.vertyll.veds.projectmanagement.task.application.dto.ReportedTask
import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogEntryResponse
import com.vertyll.veds.projectmanagement.task.application.port.outbound.ReportQueryPort
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.PageResult
import com.vertyll.veds.projectmanagement.task.domain.model.TaskReader
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.TypedQuery
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Component
internal class ReportQueryAdapter(
    private val people: TaskPeopleReader,
) : ReportQueryPort {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    override fun findReportedTasks(
        projectId: UUID,
        reader: TaskReader,
    ): List<ReportedTask> {
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT $REPORTED_TASK_COLUMNS
                    FROM TaskJpaEntity t
                    WHERE t.projectId = :projectId AND t.isActive = TRUE AND $READABLE_TASK
                    ORDER BY t.rank, t.number
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).setParameter("projectId", projectId)
                .readBy(reader)
                .resultList

        val assignees = people.assigneesFor(rows.map { it[0] as UUID })
        return rows.map { it.toReportedTask(assignees[it[0] as UUID].orEmpty()) }
    }

    override fun findProjectWorkLog(
        projectId: UUID,
        reader: TaskReader,
        readsHidden: Boolean,
        filter: ProjectTimeFilter,
        pageRequest: PageRequest,
    ): PageResult<ProjectWorkLogEntry> {
        val entries = entriesIn(readsHidden, filter)
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT t.id, t.number, t.name, t.type, t.completedAt,
                           e.id, e.authorId, e.minutes, e.workedOn, e.description, e.hidden, e.createdAt, e.updatedAt, e.version
                    $entries
                    ORDER BY e.workedOn DESC, e.createdAt DESC, e.id
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).bind(projectId, reader, filter)
                .setFirstResult(pageRequest.offset)
                .setMaxResults(pageRequest.limit)
                .resultList
        val total =
            entityManager
                .createQuery("SELECT COUNT(e) $entries", Long::class.javaObjectType)
                .bind(projectId, reader, filter)
                .singleResult

        val authors = people.peopleOf(rows.map { it[ENTRY_AUTHOR_ID] as UUID })
        return PageResult(
            content =
                rows.map { r ->
                    ProjectWorkLogEntry(
                        task = r.toReference(),
                        entry =
                            WorkLogEntryResponse(
                                id = r[ENTRY_ID] as UUID,
                                task = ObjectReference(r[0] as UUID),
                                author = authors.getValue(r[ENTRY_AUTHOR_ID] as UUID),
                                minutes = r[ENTRY_MINUTES] as Int,
                                workedOn = r[ENTRY_WORKED_ON] as LocalDate,
                                description = r[ENTRY_DESCRIPTION] as String?,
                                hidden = r[ENTRY_HIDDEN] as Boolean,
                                createdAt = r[ENTRY_CREATED_AT] as Instant,
                                updatedAt = r[ENTRY_UPDATED_AT] as Instant,
                                version = r[ENTRY_VERSION] as Long?,
                            ),
                    )
                },
            offset = pageRequest.offset,
            limit = pageRequest.limit,
            totalElements = total,
        )
    }

    override fun findTimeByPersonAndDay(
        projectId: UUID,
        reader: TaskReader,
        readsHidden: Boolean,
        filter: ProjectTimeFilter,
    ): List<PersonDay> {
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT e.authorId, e.workedOn, SUM(e.minutes)
                    ${entriesIn(readsHidden, filter)}
                    GROUP BY e.authorId, e.workedOn
                    ORDER BY e.workedOn
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).bind(projectId, reader, filter)
                .resultList

        val authors = people.peopleOf(rows.map { it[0] as UUID })
        return rows.map { r ->
            PersonDay(
                author = authors.getValue(r[0] as UUID),
                workedOn = r[1] as LocalDate,
                minutes = (r[2] as Long).toInt(),
            )
        }
    }

    private fun entriesIn(
        readsHidden: Boolean,
        filter: ProjectTimeFilter,
    ): String =
        // Constant text alone: every value a caller gives is bound in bind().
        buildString {
            append("FROM WorkLogEntryJpaEntity e JOIN TaskJpaEntity t ON t.id = e.taskId ")
            append("WHERE t.projectId = :projectId AND e.workedOn BETWEEN :from AND :to AND $READABLE_TASK")
            if (!readsHidden) append(" AND (e.hidden = FALSE OR e.authorId = :readerId)")
            if (filter.authorId != null) append(" AND e.authorId = :authorId")
        }

    private fun <T> TypedQuery<T>.bind(
        projectId: UUID,
        reader: TaskReader,
        filter: ProjectTimeFilter,
    ): TypedQuery<T> {
        val bound =
            setParameter("projectId", projectId)
                .setParameter("from", filter.from)
                .setParameter("to", filter.to)
                .readBy(reader)
        return if (filter.authorId == null) bound else bound.setParameter("authorId", filter.authorId)
    }

    private companion object {
        private const val ENTRY_ID = 5
        private const val ENTRY_AUTHOR_ID = 6
        private const val ENTRY_MINUTES = 7
        private const val ENTRY_WORKED_ON = 8
        private const val ENTRY_DESCRIPTION = 9
        private const val ENTRY_HIDDEN = 10
        private const val ENTRY_CREATED_AT = 11
        private const val ENTRY_UPDATED_AT = 12
        private const val ENTRY_VERSION = 13
    }
}
