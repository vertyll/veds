package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import java.time.LocalDate
import java.util.UUID

/** An unfinished task of the caller's, in any project they may read. */
data class AssignedTaskResponse(
    val task: TaskReferenceView,
    val projectId: UUID,
    val projectName: String,
    val priority: TaskPriority,
    val dueDate: LocalDate?,
    val statusName: String?,
    val statusNameLanguage: String?,
    val statusColor: String?,
)
