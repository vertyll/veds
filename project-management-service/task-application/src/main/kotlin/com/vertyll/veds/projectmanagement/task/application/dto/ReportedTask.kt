package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** What the reports read of a task. */
data class ReportedTask(
    val reference: TaskReferenceView,
    val priority: TaskPriority,
    val statusId: UUID?,
    val epicId: UUID?,
    val storyPoints: Int,
    val estimateMinutes: Int,
    val workedMinutes: Int,
    val dueDate: LocalDate?,
    val createdAt: Instant,
    val completedAt: Instant?,
    val assignees: List<TaskUserView>,
)
