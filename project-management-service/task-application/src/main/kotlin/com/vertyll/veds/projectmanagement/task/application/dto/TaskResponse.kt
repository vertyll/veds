package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class TaskResponse(
    val id: UUID,
    val projectId: UUID,
    val number: Int,
    val name: String,
    val description: String?,
    val priority: TaskPriority,
    val type: TaskType,
    val epicId: UUID?,
    val sprintId: UUID?,
    val storyPoints: Int?,
    val estimateMinutes: Int?,
    val dueDate: LocalDate?,
    val workedMinutes: Int,
    val statusId: UUID?,
    val completedAt: Instant?,
    val categoryIds: Set<UUID>,
    val assigneeIds: Set<UUID>,
    val accessRoleId: UUID?,
    val attachmentIds: Set<UUID>,
    val createdBy: UUID,
    val isActive: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long?,
) {
    companion object {
        fun from(task: Task): TaskResponse =
            TaskResponse(
                id = task.id,
                projectId = task.projectId,
                number = task.number,
                name = task.name,
                description = task.description,
                priority = task.priority,
                type = task.plan.type,
                epicId = task.plan.epicId,
                sprintId = task.plan.sprintId,
                storyPoints = task.plan.storyPoints,
                estimateMinutes = task.plan.estimateMinutes,
                dueDate = task.plan.dueDate,
                workedMinutes = task.workedMinutes,
                statusId = task.statusId,
                completedAt = task.completedAt,
                categoryIds = task.categoryIds,
                assigneeIds = task.assigneeIds,
                accessRoleId = task.accessRoleId,
                attachmentIds = task.attachmentIds,
                createdBy = task.createdBy,
                isActive = task.isActive,
                createdAt = task.createdAt,
                updatedAt = task.updatedAt,
                version = task.version,
            )
    }
}
