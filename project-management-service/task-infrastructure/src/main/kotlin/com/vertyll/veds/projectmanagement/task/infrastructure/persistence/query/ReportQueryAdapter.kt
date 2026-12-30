package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.application.dto.PersonDay
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectTimeFilter
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectWorkLogEntry
import com.vertyll.veds.projectmanagement.task.application.dto.ReportedTask
import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogEntryResponse
import com.vertyll.veds.projectmanagement.task.application.port.outbound.ReportQueryPort
import com.vertyll.veds.projectmanagement.task.domain.model.TaskReader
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
        val count = {
            entityManager
                .createQuery("SELECT COUNT(e) $entries", Long::class.javaObjectType)
                .bind(projectId, reader, filter)
                .singleResult
        }
        val page =
            PageResult.read(pageRequest, count, NEWEST_WORK_FIRST::keysOf) { place, limit ->
                val query =
                    entityManager
                        .createQuery(
                            """
                            SELECT t.id, t.number, t.name, t.type, t.completedAt, e.id, e.authorId, e.minutes,
                                   e.workDate, e.description, e.hidden, e.createdAt, e.updatedAt, e.version,
                                   ${NEWEST_WORK_FIRST.columns}
                            $entries AND ${NEWEST_WORK_FIRST.isBeyond(place)}
                            ORDER BY ${NEWEST_WORK_FIRST.orderFrom(place)}
                            """.trimIndent(),
                            Array<Any>::class.java,
                        ).bind(projectId, reader, filter)
                NEWEST_WORK_FIRST.read(query, place, limit)
            }

        val authors = people.peopleOf(page.content.map { it[ENTRY_AUTHOR_ID] as UUID })
        return page.map { r ->
            ProjectWorkLogEntry(
                task = r.toReference(),
                entry =
                    WorkLogEntryResponse(
                        id = r[ENTRY_ID] as UUID,
                        task = ObjectReference(r[0] as UUID),
                        author = authors.getValue(r[ENTRY_AUTHOR_ID] as UUID),
                        duration = Duration.ofMinutes((r[ENTRY_MINUTES] as Int).toLong()),
                        workDate = r[ENTRY_WORK_DATE] as LocalDate,
                        description = r[ENTRY_DESCRIPTION] as String?,
                        hidden = r[ENTRY_HIDDEN] as Boolean,
                        createdAt = r[ENTRY_CREATED_AT] as Instant,
                        updatedAt = r[ENTRY_UPDATED_AT] as Instant,
                        version = r[ENTRY_VERSION] as Long?,
                    ),
            )
        }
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
                    SELECT e.authorId, e.workDate, SUM(e.minutes)
                    ${entriesIn(readsHidden, filter)}
                    GROUP BY e.authorId, e.workDate
                    ORDER BY e.workDate
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).bind(projectId, reader, filter)
                .resultList

        val authors = people.peopleOf(rows.map { it[0] as UUID })
        return rows.map { r ->
            PersonDay(
                author = authors.getValue(r[0] as UUID),
                workDate = r[1] as LocalDate,
                duration = Duration.ofMinutes(r[2] as Long),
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
            append("WHERE t.projectId = :projectId AND e.workDate BETWEEN :from AND :to AND $READABLE_TASK")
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
        private const val ENTRY_WORK_DATE = 8
        private const val ENTRY_DESCRIPTION = 9
        private const val ENTRY_HIDDEN = 10
        private const val ENTRY_CREATED_AT = 11
        private const val ENTRY_UPDATED_AT = 12
        private const val ENTRY_VERSION = 13
    }
}
