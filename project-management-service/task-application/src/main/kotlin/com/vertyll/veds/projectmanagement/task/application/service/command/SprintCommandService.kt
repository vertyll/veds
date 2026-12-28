package com.vertyll.veds.projectmanagement.task.application.service.command

import com.vertyll.veds.projectmanagement.task.application.command.CompleteSprintCommand
import com.vertyll.veds.projectmanagement.task.application.command.DescribeSprintCommand
import com.vertyll.veds.projectmanagement.task.application.command.StartSprintCommand
import com.vertyll.veds.projectmanagement.task.application.dto.SprintResponse
import com.vertyll.veds.projectmanagement.task.application.port.inbound.command.SprintCommandUseCase
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.application.service.TaskReferenceValidator
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.model.SprintOutcome
import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.model.VersionGuard
import com.vertyll.veds.projectmanagement.task.domain.repository.SprintRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import com.vertyll.veds.sharederror.ApiException
import java.util.UUID

class SprintCommandService(
    private val sprintRepository: SprintRepository,
    private val taskRepository: TaskRepository,
    private val authorization: TaskAuthorizationService,
    private val references: TaskReferenceValidator,
) : SprintCommandUseCase {
    override fun createSprint(
        projectId: UUID,
        command: DescribeSprintCommand,
        actorId: UUID,
    ): SprintResponse {
        authorization.requireProjectPermission(projectId, actorId, TaskPermission.MANAGE_TASKS)
        val sprint =
            Sprint.create(
                projectId = projectId,
                name = command.name,
                goal = command.goal,
                startDate = command.startDate,
                endDate = command.endDate,
            )
        return SprintResponse.from(sprintRepository.save(sprint))
    }

    override fun updateSprint(
        sprintId: UUID,
        command: DescribeSprintCommand,
        actorId: UUID,
        version: Long?,
    ): SprintResponse {
        val sprint = managed(sprintId, actorId)
        VersionGuard.requireMatch(currentVersion = sprint.version, expectedVersion = version) { ApiException(TaskError.VERSION_MISMATCH) }
        // A sprint that was started keeps the dates it has unless the change names others.
        val startDate = command.startDate ?: sprint.startDate.takeUnless { sprint.isPlanned }
        val endDate = command.endDate ?: sprint.endDate.takeUnless { sprint.isPlanned }
        if (startDate != null && endDate?.isBefore(startDate) == true) throw refusal(TaskError.SPRINT_DATES_OUT_OF_ORDER, sprintId)

        val described = sprint.describe(newName = command.name, newGoal = command.goal, newStartDate = startDate, newEndDate = endDate)
        return SprintResponse.from(sprintRepository.save(described))
    }

    override fun startSprint(
        sprintId: UUID,
        command: StartSprintCommand,
        actorId: UUID,
    ): SprintResponse {
        val sprint = managed(sprintId, actorId)
        if (!sprint.isPlanned) throw refusal(TaskError.SPRINT_NOT_PLANNED, sprintId)
        if (sprintRepository.findAllByProjectId(sprint.projectId).any { it.isActive }) {
            throw refusal(TaskError.SPRINT_ALREADY_ACTIVE, sprintId)
        }

        val points = SprintOutcome.of(tasksIn(sprintId)).totalPoints
        return SprintResponse.from(sprintRepository.save(sprint.start(from = command.startDate, until = command.endDate, points = points)))
    }

    override fun completeSprint(
        sprintId: UUID,
        command: CompleteSprintCommand,
        actorId: UUID,
    ): SprintResponse {
        val sprint = managed(sprintId, actorId)
        if (!sprint.isActive) throw refusal(TaskError.SPRINT_NOT_ACTIVE, sprintId)
        command.nextSprintId?.let { next ->
            if (next == sprintId) throw refusal(TaskError.SPRINT_CLOSED, next)
            references.requireOpenSprint(projectId = sprint.projectId, sprintId = next)
        }

        val tasks = tasksIn(sprintId)
        val completed = sprintRepository.save(sprint.complete(SprintOutcome.of(tasks)))
        moveTo(command.nextSprintId, tasks.filterNot { it.isCompleted })
        return SprintResponse.from(completed)
    }

    override fun deleteSprint(
        sprintId: UUID,
        actorId: UUID,
    ) {
        val sprint = managed(sprintId, actorId)
        if (!sprint.isPlanned) throw refusal(TaskError.SPRINT_NOT_PLANNED, sprintId)
        moveTo(null, taskRepository.findAllBySprintId(sprintId))
        sprintRepository.delete(sprintId)
    }

    private fun managed(
        sprintId: UUID,
        actorId: UUID,
    ): Sprint {
        val sprint = sprintRepository.findById(sprintId) ?: throw refusal(TaskError.SPRINT_NOT_FOUND, sprintId)
        authorization.requireProjectPermission(sprint.projectId, actorId, TaskPermission.MANAGE_TASKS)
        return sprint
    }

    private fun tasksIn(sprintId: UUID): List<Task> = taskRepository.findAllBySprintId(sprintId).filter { it.isActive }

    private fun moveTo(
        sprintId: UUID?,
        tasks: List<Task>,
    ) {
        if (tasks.isNotEmpty()) {
            taskRepository.saveAll(tasks.map { it.planAs(it.plan.copy(sprintId = sprintId)) })
        }
    }

    private fun refusal(
        reason: TaskError,
        sprintId: UUID,
    ) = ApiException(reason, mapOf("sprintId" to sprintId.toString()))
}
