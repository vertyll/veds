package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class TaskResponse(
    val id: UUID,
    val project: ObjectReference,
    val number: Int,
    val name: String,
    val description: String?,
    val priority: TaskPriority,
    val type: TaskType,
    val epic: ObjectReference?,
    val sprint: ObjectReference?,
    val storyPoints: Int?,
    val estimatedDuration: Duration?,
    val dueDate: LocalDate?,
    val workedDuration: Duration,
    val status: ObjectReference?,
    val completedAt: Instant?,
    val categories: List<ObjectReference>,
    val assignees: List<ObjectReference>,
    val accessRole: ObjectReference?,
    val attachments: List<ObjectReference>,
    val createdBy: ObjectReference,
    val isActive: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long?,
) {
    companion object {
        fun from(task: Task): TaskResponse =
            TaskResponse(
                id = task.id,
                project = ObjectReference(task.projectId),
                number = task.number,
                name = task.name,
                description = task.description,
                priority = task.priority,
                type = task.plan.type,
                epic = ObjectReference.ofNullable(task.plan.epicId),
                sprint = ObjectReference.ofNullable(task.plan.sprintId),
                storyPoints = task.plan.storyPoints,
                estimatedDuration = task.plan.estimateMinutes?.let { Duration.ofMinutes(it.toLong()) },
                dueDate = task.plan.dueDate,
                workedDuration = Duration.ofMinutes(task.workedMinutes.toLong()),
                status = ObjectReference.ofNullable(task.statusId),
                completedAt = task.completedAt,
                categories = task.categoryIds.map(::ObjectReference),
                assignees = task.assigneeIds.map(::ObjectReference),
                accessRole = ObjectReference.ofNullable(task.accessRoleId),
                attachments = task.attachmentIds.map(::ObjectReference),
                createdBy = ObjectReference(task.createdBy),
                isActive = task.isActive,
                createdAt = task.createdAt,
                updatedAt = task.updatedAt,
                version = task.version,
            )
    }
}
