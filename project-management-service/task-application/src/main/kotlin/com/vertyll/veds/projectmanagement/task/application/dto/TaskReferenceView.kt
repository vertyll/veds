package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import java.util.UUID

/** Enough of a task to name it and link to it. */
data class TaskReferenceView(
    val id: UUID,
    val number: Int,
    val name: String,
    val type: TaskType,
    val completed: Boolean,
)
