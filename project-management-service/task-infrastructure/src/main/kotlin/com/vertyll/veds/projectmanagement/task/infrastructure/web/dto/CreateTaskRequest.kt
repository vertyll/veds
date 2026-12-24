package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.CreateTaskCommand
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.util.UUID

data class CreateTaskRequest(
    @field:NotBlank(message = "validation.task.name_required")
    @field:Size(max = 255, message = "validation.task.name_too_long")
    val name: String = "",
    val description: String? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val type: TaskType = TaskType.TASK,
    val epicId: UUID? = null,
    val sprintId: UUID? = null,
    @field:Min(value = 0, message = "validation.task.points_negative")
    val storyPoints: Int? = null,
    @field:Min(value = 0, message = "validation.task.estimate_negative")
    val estimateMinutes: Int? = null,
    val dueDate: LocalDate? = null,
    val statusId: UUID? = null,
    val categoryIds: Set<UUID> = emptySet(),
    val assigneeIds: Set<UUID> = emptySet(),
    val accessRoleId: UUID? = null,
    val attachmentIds: Set<UUID> = emptySet(),
) {
    fun toCommand(projectId: UUID): CreateTaskCommand =
        CreateTaskCommand(
            projectId = projectId,
            name = name,
            description = description,
            priority = priority,
            plan = taskPlanOf(type, epicId, sprintId, storyPoints, estimateMinutes, dueDate),
            statusId = statusId,
            categoryIds = categoryIds,
            assigneeIds = assigneeIds,
            accessRoleId = accessRoleId,
            attachmentIds = attachmentIds,
        )
}
