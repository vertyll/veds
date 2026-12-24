package com.vertyll.veds.projectmanagement.task.application.service.command

import com.vertyll.veds.projectmanagement.task.application.command.BatchDeleteTasksCommand
import com.vertyll.veds.projectmanagement.task.application.command.ChangeTaskAssigneesCommand
import com.vertyll.veds.projectmanagement.task.application.command.ChangeTaskStatusCommand
import com.vertyll.veds.projectmanagement.task.application.command.CreateTaskCommand
import com.vertyll.veds.projectmanagement.task.application.command.PlaceTaskCommand
import com.vertyll.veds.projectmanagement.task.application.command.UpdateTaskCommand
import com.vertyll.veds.projectmanagement.task.application.dto.Actor
import com.vertyll.veds.projectmanagement.task.application.dto.TaskResponse
import com.vertyll.veds.projectmanagement.task.application.port.inbound.command.TaskCommandUseCase
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskEventPublisherPort
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.application.service.TaskReferenceValidator
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.model.TaskRank
import com.vertyll.veds.projectmanagement.task.domain.model.VersionGuard
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskCommentRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.UserDirectoryRepository
import com.vertyll.veds.sharederror.ApiException
import java.util.UUID

class TaskCommandService(
    private val taskRepository: TaskRepository,
    private val commentRepository: TaskCommentRepository,
    private val userDirectory: UserDirectoryRepository,
    private val authorization: TaskAuthorizationService,
    private val references: TaskReferenceValidator,
    private val eventPublisher: TaskEventPublisherPort,
) : TaskCommandUseCase {
    override fun createTask(
        command: CreateTaskCommand,
        actor: Actor,
    ): TaskResponse {
        authorization.requireProjectPermission(projectId = command.projectId, actorId = actor.id, permission = TaskPermission.MANAGE_TASKS)
        references.validate(
            projectId = command.projectId,
            statusId = command.statusId,
            categoryIds = command.categoryIds,
            assigneeIds = command.assigneeIds,
        )
        references.validatePlan(command.projectId, command.plan)

        userDirectory.save(actor.toUserRef())

        val task =
            taskRepository.save(
                Task.create(
                    projectId = command.projectId,
                    number = taskRepository.highestNumberIn(command.projectId) + 1,
                    name = command.name,
                    description = command.description,
                    priority = command.priority,
                    statusId = command.statusId,
                    categoryIds = command.categoryIds,
                    assigneeIds = command.assigneeIds,
                    createdBy = actor.id,
                    accessRoleId = command.accessRoleId,
                    attachmentIds = command.attachmentIds,
                    plan = command.plan,
                    rank = TaskRank.after(taskRepository.highestRankIn(command.projectId)),
                    completed = references.isCompleted(projectId = command.projectId, statusId = command.statusId),
                ),
            )

        eventPublisher.publishTaskCreated(
            taskId = task.id,
            projectId = task.projectId,
            name = task.name,
            createdBy = actor.id,
            assigneeIds = task.assigneeIds,
        )

        return TaskResponse.from(task)
    }

    override fun updateTask(
        taskId: UUID,
        command: UpdateTaskCommand,
        actor: Actor,
        version: Long?,
    ): TaskResponse {
        val task = authorization.requireTaskPermission(taskId, actor.id, TaskPermission.MANAGE_TASKS)

        VersionGuard.requireMatch(currentVersion = task.version, expectedVersion = version) { ApiException(TaskError.VERSION_MISMATCH) }
        references.validate(
            projectId = task.projectId,
            statusId = command.statusId,
            categoryIds = command.categoryIds,
            assigneeIds = command.assigneeIds,
        )
        references.validatePlan(task.projectId, command.plan, task)

        val previousAssignees = task.assigneeIds
        val previousStatus = task.statusId

        val updated =
            taskRepository.save(
                task
                    .describe(newName = command.name, newDescription = command.description)
                    .reprioritise(command.priority)
                    .planAs(command.plan)
                    .moveTo(command.statusId, references.isCompleted(projectId = task.projectId, statusId = command.statusId))
                    .categoriseAs(command.categoryIds)
                    .assignTo(command.assigneeIds)
                    .restrictTo(command.accessRoleId)
                    .withAttachments(command.attachmentIds),
            )

        if (task.plan.isEpic && !updated.plan.isEpic) {
            releaseTasksOf(updated)
        }
        if (updated.assigneeIds != previousAssignees) {
            eventPublisher.publishTaskAssigned(
                taskId = updated.id,
                projectId = updated.projectId,
                assigneeIds = updated.assigneeIds,
                assignedBy = actor.id,
            )
        }
        if (updated.statusId != previousStatus) {
            eventPublisher.publishTaskStatusChanged(
                taskId = updated.id,
                projectId = updated.projectId,
                statusId = updated.statusId,
                changedBy = actor.id,
            )
        }

        return TaskResponse.from(updated)
    }

    override fun changeStatus(
        taskId: UUID,
        command: ChangeTaskStatusCommand,
        actor: Actor,
        version: Long?,
    ): TaskResponse {
        val task = authorization.requireTaskPermission(taskId, actor.id, TaskPermission.MANAGE_TASKS)

        VersionGuard.requireMatch(currentVersion = task.version, expectedVersion = version) { ApiException(TaskError.VERSION_MISMATCH) }
        references.validate(projectId = task.projectId, statusId = command.statusId, categoryIds = emptySet(), assigneeIds = emptySet())

        val moved = task.moveTo(command.statusId, references.isCompleted(projectId = task.projectId, statusId = command.statusId))
        if (moved === task) {
            return TaskResponse.from(task)
        }

        val saved = taskRepository.save(moved)
        eventPublisher.publishTaskStatusChanged(
            taskId = saved.id,
            projectId = saved.projectId,
            statusId = saved.statusId,
            changedBy = actor.id,
        )
        return TaskResponse.from(saved)
    }

    override fun changeAssignees(
        taskId: UUID,
        command: ChangeTaskAssigneesCommand,
        actor: Actor,
        version: Long?,
    ): TaskResponse {
        val task = authorization.requireTaskPermission(taskId, actor.id, TaskPermission.MANAGE_TASKS)

        VersionGuard.requireMatch(currentVersion = task.version, expectedVersion = version) { ApiException(TaskError.VERSION_MISMATCH) }
        if (command.assigneeIds == task.assigneeIds) {
            return TaskResponse.from(task)
        }
        // Somebody who has left the project may stay on a task they had, but is not given another.
        references.validate(
            projectId = task.projectId,
            statusId = null,
            categoryIds = emptySet(),
            assigneeIds = command.assigneeIds - task.assigneeIds,
        )

        val saved = taskRepository.save(task.assignTo(command.assigneeIds))
        eventPublisher.publishTaskAssigned(
            taskId = saved.id,
            projectId = saved.projectId,
            assigneeIds = saved.assigneeIds,
            assignedBy = actor.id,
        )
        return TaskResponse.from(saved)
    }

    override fun placeTask(
        taskId: UUID,
        command: PlaceTaskCommand,
        actor: Actor,
        version: Long?,
    ): TaskResponse {
        val task = authorization.requireTaskPermission(taskId, actor.id, TaskPermission.MANAGE_TASKS)
        VersionGuard.requireMatch(currentVersion = task.version, expectedVersion = version) { ApiException(TaskError.VERSION_MISMATCH) }
        if (task.plan.isEpic && command.sprintId != null) {
            throw ApiException(TaskError.EPIC_STANDS_ALONE, mapOf("taskId" to taskId.toString()))
        }
        val plan = task.plan.copy(sprintId = command.sprintId)
        references.validate(projectId = task.projectId, statusId = command.statusId, categoryIds = emptySet(), assigneeIds = emptySet())
        references.validatePlan(task.projectId, plan, task)

        val rank = rankBefore(projectId = task.projectId, beforeTaskId = command.beforeTaskId)
        val placed =
            taskRepository.save(
                task
                    .planAs(plan)
                    .moveTo(command.statusId, references.isCompleted(projectId = task.projectId, statusId = command.statusId))
                    .rankAt(rank),
            )

        if (placed.statusId != task.statusId) {
            eventPublisher.publishTaskStatusChanged(
                taskId = placed.id,
                projectId = placed.projectId,
                statusId = placed.statusId,
                changedBy = actor.id,
            )
        }

        return TaskResponse.from(placed)
    }

    private fun rankBefore(
        projectId: UUID,
        beforeTaskId: UUID?,
    ): Long {
        beforeTaskId ?: return TaskRank.after(taskRepository.highestRankIn(projectId))
        return freeRankBefore(projectId = projectId, beforeTaskId = beforeTaskId) ?: run {
            taskRepository.respaceRanks(projectId)
            freeRankBefore(projectId = projectId, beforeTaskId = beforeTaskId)
                ?: error("no rank is free in project $projectId after its ranks were spread")
        }
    }

    private fun freeRankBefore(
        projectId: UUID,
        beforeTaskId: UUID,
    ): Long? {
        val next =
            taskRepository.findById(beforeTaskId)?.takeIf { it.projectId == projectId }
                ?: throw ApiException(TaskError.TASK_NOT_FOUND, mapOf("taskId" to beforeTaskId.toString()))
        return TaskRank.between(lower = taskRepository.highestRankBelow(projectId, next.rank), upper = next.rank)
    }

    private fun releaseTasksOf(epic: Task) {
        val tasks = taskRepository.findAllByEpicId(epic.id)
        if (tasks.isNotEmpty()) {
            taskRepository.saveAll(tasks.map { it.planAs(it.plan.copy(epicId = null)) })
        }
    }

    override fun archiveTask(
        taskId: UUID,
        actor: Actor,
        version: Long?,
    ) {
        val task = authorization.requireTaskPermission(taskId, actor.id, TaskPermission.MANAGE_TASKS)

        VersionGuard.requireMatch(currentVersion = task.version, expectedVersion = version) { ApiException(TaskError.VERSION_MISMATCH) }

        taskRepository.save(task.archive())
        releaseTasksOf(task)
        commentRepository.deleteAllByTaskId(task.id)
        eventPublisher.publishTaskArchived(taskId = task.id, projectId = task.projectId)
    }

    override fun archiveTasks(
        command: BatchDeleteTasksCommand,
        actor: Actor,
    ): Int {
        val tasks =
            command.taskIds.map { id ->
                authorization.requireTaskPermission(taskId = id, actorId = actor.id, permission = TaskPermission.MANAGE_TASKS)
            }

        if (tasks.isEmpty()) return 0

        taskRepository.saveAll(tasks.map { it.archive() })
        tasks.forEach { task ->
            releaseTasksOf(task)
            commentRepository.deleteAllByTaskId(task.id)
            eventPublisher.publishTaskArchived(taskId = task.id, projectId = task.projectId)
        }
        return tasks.size
    }
}
