package com.vertyll.veds.projectmanagement.task.application.service

import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPlan
import com.vertyll.veds.projectmanagement.task.domain.repository.ProjectDirectoryRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.SprintRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import com.vertyll.veds.sharederror.ApiException
import java.util.UUID

class TaskReferenceValidator(
    private val projectDirectory: ProjectDirectoryRepository,
    private val taskRepository: TaskRepository,
    private val sprintRepository: SprintRepository,
) {
    /** Whether the status, one of the project's or none, stands for finished work. */
    fun isCompleted(
        projectId: UUID,
        statusId: UUID?,
    ): Boolean = statusId != null && projectDirectory.findStatuses(projectId).any { it.statusId == statusId && it.completed }

    /** [current] is the task being changed: what it already belongs to stays allowed, such as a sprint since completed. */
    fun validatePlan(
        projectId: UUID,
        plan: TaskPlan,
        current: Task? = null,
    ) {
        plan.epicId?.takeIf { it != current?.plan?.epicId }?.let { epicId ->
            val epic = taskRepository.findById(epicId)
            if (epic?.groupsTasksOf(projectId) != true || epicId == current?.id) {
                throw ApiException(TaskError.EPIC_NOT_IN_PROJECT, mapOf("epicId" to epicId.toString()))
            }
        }
        plan.sprintId?.takeIf { it != current?.plan?.sprintId }?.let { requireOpenSprint(projectId, it) }
    }

    fun requireOpenSprint(
        projectId: UUID,
        sprintId: UUID,
    ) {
        val sprint = sprintRepository.findById(sprintId)
        if (sprint == null || sprint.projectId != projectId) {
            throw ApiException(TaskError.SPRINT_NOT_IN_PROJECT, mapOf("sprintId" to sprintId.toString()))
        }
        if (sprint.isCompleted) {
            throw ApiException(TaskError.SPRINT_CLOSED, mapOf("sprintId" to sprintId.toString()))
        }
    }

    fun validate(
        projectId: UUID,
        statusId: UUID?,
        categoryIds: Set<UUID>,
        assigneeIds: Set<UUID>,
    ) {
        statusId?.let { requested ->
            val known = projectDirectory.findStatuses(projectId).any { it.statusId == requested }
            if (!known) {
                throw ApiException(TaskError.STATUS_NOT_IN_PROJECT, mapOf("statusId" to requested.toString()))
            }
        }

        if (categoryIds.isNotEmpty()) {
            val known = projectDirectory.findCategories(projectId).map { it.categoryId }.toSet()
            val unknown = categoryIds - known
            if (unknown.isNotEmpty()) {
                throw ApiException(
                    TaskError.CATEGORY_NOT_IN_PROJECT,
                    mapOf("categoryIds" to unknown.map { it.toString() }),
                )
            }
        }

        if (assigneeIds.isNotEmpty()) {
            val members = projectDirectory.findMemberships(projectId).map { it.userId }.toSet()
            val outsiders = assigneeIds - members
            if (outsiders.isNotEmpty()) {
                throw ApiException(
                    TaskError.ASSIGNEE_NOT_A_MEMBER,
                    mapOf("userIds" to outsiders.map { it.toString() }),
                )
            }
        }
    }

    private fun Task.groupsTasksOf(ownerId: UUID): Boolean = projectId == ownerId && plan.isEpic && isActive
}
