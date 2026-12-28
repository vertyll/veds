package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class TaskListItemResponse(
    val id: UUID,
    val project: ObjectReference,
    val number: Int,
    val name: String,
    val priority: TaskPriority,
    val type: TaskType,
    val epic: TaskReferenceView?,
    val sprint: ObjectReference?,
    val storyPoints: Int?,
    val estimatedDuration: Duration?,
    val dueDate: LocalDate?,
    val status: TaskStatusView?,
    val categories: List<TaskCategoryView>,
    val assignees: List<TaskUserView>,
    val completedAt: Instant?,
    val commentCount: Int,
    val workedDuration: Duration,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long?,
)
