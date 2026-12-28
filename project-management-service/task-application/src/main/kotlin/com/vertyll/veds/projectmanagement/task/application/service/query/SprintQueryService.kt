package com.vertyll.veds.projectmanagement.task.application.service.query

import com.vertyll.veds.projectmanagement.task.application.dto.BurndownDay
import com.vertyll.veds.projectmanagement.task.application.dto.SprintBurndownResponse
import com.vertyll.veds.projectmanagement.task.application.dto.SprintResponse
import com.vertyll.veds.projectmanagement.task.application.port.inbound.query.SprintQueryUseCase
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.model.SprintOutcome
import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.repository.SprintRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import com.vertyll.veds.sharederror.ApiException
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

class SprintQueryService(
    private val sprintRepository: SprintRepository,
    private val taskRepository: TaskRepository,
    private val authorization: TaskAuthorizationService,
    private val clock: Clock,
) : SprintQueryUseCase {
    override fun getSprints(
        projectId: UUID,
        actorId: UUID,
    ): List<SprintResponse> {
        authorization.requireProjectPermission(projectId, actorId, TaskPermission.VIEW_TASKS)
        return sprintRepository.findAllByProjectId(projectId).map(SprintResponse::from)
    }

    override fun getBurndown(
        sprintId: UUID,
        actorId: UUID,
    ): SprintBurndownResponse {
        val sprint =
            sprintRepository.findById(sprintId)
                ?: throw ApiException(TaskError.SPRINT_NOT_FOUND, mapOf("sprintId" to sprintId.toString()))
        authorization.requireProjectPermission(sprint.projectId, actorId, TaskPermission.VIEW_TASKS)

        val tasks = taskRepository.findAllBySprintId(sprintId).filter { it.isActive }
        val outcome = sprint.outcome ?: SprintOutcome.of(tasks)
        return SprintBurndownResponse(
            sprint = SprintResponse.from(sprint),
            totalPoints = outcome.totalPoints,
            totalTasks = outcome.totalTasks,
            days = daysOf(sprint).map { day -> remainingOn(day, outcome, tasks) },
        )
    }

    private fun daysOf(sprint: Sprint): List<LocalDate> {
        val first = sprint.startDate ?: return emptyList()
        val planned = sprint.endDate ?: return emptyList()
        if (sprint.isPlanned) return emptyList()
        // A sprint that ran over its end is drawn until it was completed, or until today.
        val closed = sprint.completedAt?.let { LocalDate.ofInstant(it, clock.zone) } ?: LocalDate.now(clock)
        return first.datesUntil(listOf(planned, closed).max().plusDays(1)).toList()
    }

    private fun remainingOn(
        day: LocalDate,
        outcome: SprintOutcome,
        tasks: List<Task>,
    ): BurndownDay {
        if (day.isAfter(LocalDate.now(clock))) return BurndownDay(date = day, remainingPoints = null, remainingTasks = null)
        val completed =
            tasks.filter { task -> task.completedAt?.let { !LocalDate.ofInstant(it, clock.zone).isAfter(day) } == true }
        return BurndownDay(
            date = day,
            remainingPoints = outcome.totalPoints - completed.sumOf { it.plan.storyPoints ?: 0 },
            remainingTasks = outcome.totalTasks - completed.size,
        )
    }
}
