package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class TaskListItemResponse(
    val id: UUID,
    val projectId: UUID,
    val number: Int,
    val name: String,
    val priority: TaskPriority,
    val type: TaskType,
    val epic: TaskReferenceView?,
    val sprintId: UUID?,
    val storyPoints: Int?,
    val estimateMinutes: Int?,
    val dueDate: LocalDate?,
    val statusId: UUID?,
    val statusName: String?,
    val statusNameLanguage: String?,
    val statusColor: String?,
    val categories: List<TaskCategoryView>,
    val assignees: List<TaskUserView>,
    val completedAt: Instant?,
    val commentCount: Int,
    val workedMinutes: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long?,
)
