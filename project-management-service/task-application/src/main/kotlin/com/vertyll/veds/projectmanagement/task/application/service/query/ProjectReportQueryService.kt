package com.vertyll.veds.projectmanagement.task.application.service.query

import com.vertyll.veds.projectmanagement.task.application.dto.AssigneeLoad
import com.vertyll.veds.projectmanagement.task.application.dto.EpicProgress
import com.vertyll.veds.projectmanagement.task.application.dto.PagedResponse
import com.vertyll.veds.projectmanagement.task.application.dto.PaginationMeta
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectSummaryResponse
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectTimeFilter
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectWorkLogResponse
import com.vertyll.veds.projectmanagement.task.application.dto.ReportedTask
import com.vertyll.veds.projectmanagement.task.application.dto.StatusCount
import com.vertyll.veds.projectmanagement.task.application.dto.TaskUserView
import com.vertyll.veds.projectmanagement.task.application.dto.WeekFlow
import com.vertyll.veds.projectmanagement.task.application.port.inbound.query.ProjectReportQueryUseCase
import com.vertyll.veds.projectmanagement.task.application.port.outbound.ReportQueryPort
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.projectmanagement.task.domain.repository.ProjectDirectoryRepository
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.UUID

class ProjectReportQueryService(
    private val reports: ReportQueryPort,
    private val projectDirectory: ProjectDirectoryRepository,
    private val authorization: TaskAuthorizationService,
    private val clock: Clock,
) : ProjectReportQueryUseCase {
    override fun getSummary(
        projectId: UUID,
        actorId: UUID,
        language: LanguageTag,
    ): ProjectSummaryResponse {
        authorization.requireProjectPermission(projectId, actorId, TaskPermission.VIEW_TASKS)
        val all = reports.findReportedTasks(projectId, authorization.readerOf(projectId, actorId))
        val (epics, tasks) = all.partition { it.reference.type == TaskType.EPIC }
        val (completed, open) = tasks.partition { it.reference.completed }
        val today = LocalDate.now(clock)

        return ProjectSummaryResponse(
            total = tasks.size,
            completed = completed.size,
            overdue = open.count { it.dueDate?.isBefore(today) == true },
            totalPoints = tasks.sumOf { it.storyPoints },
            completedPoints = completed.sumOf { it.storyPoints },
            estimateMinutes = tasks.sumOf { it.estimateMinutes },
            workedMinutes = all.sumOf { it.workedMinutes },
            byStatus = byStatus(projectId, tasks, language),
            byPriority = TaskPriority.entries.associateWith { priority -> open.count { it.priority == priority } },
            byType = (TaskType.entries - TaskType.EPIC).associateWith { type -> tasks.count { it.reference.type == type } },
            byAssignee = byAssignee(open),
            epics = epics.map { progressOf(it, tasks) },
            weeks = weeksUntil(today, tasks),
        )
    }

    override fun getWorkLog(
        projectId: UUID,
        actorId: UUID,
        filter: ProjectTimeFilter,
        pageRequest: PageRequest,
    ): ProjectWorkLogResponse {
        authorization.requireProjectPermission(projectId, actorId, TaskPermission.VIEW_TASKS)
        val reader = authorization.readerOf(projectId, actorId)
        val readsHidden = TaskPermission.VIEW_HIDDEN_WORK_LOG in authorization.effectivePermissions(projectId, actorId)

        val page = reports.findProjectWorkLog(projectId, reader, readsHidden, filter, pageRequest)
        val days = reports.findTimeByPersonAndDay(projectId, reader, readsHidden, filter)
        return ProjectWorkLogResponse(
            entries = PagedResponse(items = page.content, pagination = PaginationMeta.of(page)),
            totalMinutes = days.sumOf { it.minutes },
            days = days,
        )
    }

    private fun byStatus(
        projectId: UUID,
        tasks: List<ReportedTask>,
        language: LanguageTag,
    ): List<StatusCount> {
        val statuses = projectDirectory.findStatuses(projectId)
        val known = statuses.map { it.statusId }.toSet()
        val counts = tasks.groupingBy { task -> task.statusId?.takeIf { it in known } }.eachCount()
        val named =
            statuses.map { status ->
                StatusCount(
                    statusId = status.statusId,
                    name = status.resolve(language).name,
                    color = status.color,
                    tasks = counts[status.statusId] ?: 0,
                )
            }
        val without = counts[null] ?: return named
        return listOf(StatusCount(statusId = null, name = null, color = null, tasks = without)) + named
    }

    private fun byAssignee(open: List<ReportedTask>): List<AssigneeLoad> {
        val assigned =
            open
                .flatMap { task -> task.assignees.map { it to task } }
                .groupBy({ it.first }, { it.second })
                .map { (user, tasks) -> loadOf(user, tasks) }
                .sortedByDescending { it.openTasks }
        val nobodys = open.filter { it.assignees.isEmpty() }
        return if (nobodys.isEmpty()) assigned else assigned + loadOf(null, nobodys)
    }

    private fun loadOf(
        user: TaskUserView?,
        tasks: List<ReportedTask>,
    ) = AssigneeLoad(user = user, openTasks = tasks.size, openPoints = tasks.sumOf { it.storyPoints })

    private fun progressOf(
        epic: ReportedTask,
        tasks: List<ReportedTask>,
    ): EpicProgress {
        val own = tasks.filter { it.epicId == epic.reference.id }
        val completed = own.filter { it.reference.completed }
        return EpicProgress(
            epic = epic.reference,
            dueDate = epic.dueDate,
            tasks = own.size,
            completedTasks = completed.size,
            points = own.sumOf { it.storyPoints },
            completedPoints = completed.sumOf { it.storyPoints },
        )
    }

    private fun weeksUntil(
        today: LocalDate,
        tasks: List<ReportedTask>,
    ): List<WeekFlow> {
        val created = tasks.groupingBy { weekOf(it.createdAt) }.eachCount()
        val completed = tasks.mapNotNull { it.completedAt }.groupingBy { weekOf(it) }.eachCount()
        val current = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (WEEKS_SHOWN - 1 downTo 0).map { ago ->
            val week = current.minusWeeks(ago.toLong())
            WeekFlow(startsOn = week, created = created[week] ?: 0, completed = completed[week] ?: 0)
        }
    }

    private fun weekOf(moment: Instant): LocalDate =
        LocalDate.ofInstant(moment, clock.zone).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private companion object {
        private const val WEEKS_SHOWN = 12
    }
}
