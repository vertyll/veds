package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import java.time.LocalDate

/** An unfinished task of the caller's, in any project they may read. */
data class AssignedTaskResponse(
    val task: TaskReferenceView,
    val project: TaskProjectView,
    val priority: TaskPriority,
    val dueDate: LocalDate?,
    val status: TaskStatusView?,
)
