package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.CreateTaskCommand
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.shared.web.http.trimmedOrNull
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.hibernate.validator.constraints.time.DurationMin
import java.time.Duration
import java.time.LocalDate
import java.util.UUID

data class CreateTaskRequest(
    @field:NotBlank(message = "validation.task.nameRequired")
    @field:Size(max = 255, message = "validation.task.nameTooLong")
    val name: String = "",
    val description: String? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val type: TaskType = TaskType.TASK,
    val epic: ObjectReference? = null,
    val sprint: ObjectReference? = null,
    @field:Min(value = 0, message = "validation.task.pointsNegative")
    val storyPoints: Int? = null,
    @field:DurationMin(message = "validation.task.estimateNegative")
    @field:WholeMinutes
    val estimatedDuration: Duration? = null,
    val dueDate: LocalDate? = null,
    val status: ObjectReference? = null,
    val categories: Set<ObjectReference> = emptySet(),
    val assignees: Set<ObjectReference> = emptySet(),
    val accessRole: ObjectReference? = null,
    val attachments: Set<ObjectReference> = emptySet(),
) {
    fun toCommand(projectId: UUID): CreateTaskCommand =
        CreateTaskCommand(
            projectId = projectId,
            name = name.trim(),
            description = description.trimmedOrNull(),
            priority = priority,
            plan =
                taskPlanOf(
                    type = type,
                    epicId = epic?.id,
                    sprintId = sprint?.id,
                    storyPoints = storyPoints,
                    estimateMinutes = estimatedDuration?.toMinutes()?.toInt(),
                    dueDate = dueDate,
                ),
            statusId = status?.id,
            categoryIds = categories.ids(),
            assigneeIds = assignees.ids(),
            accessRoleId = accessRole?.id,
            attachmentIds = attachments.ids(),
        )
}
