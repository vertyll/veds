package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSortOrder
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.sharedpaging.PageRequest
import java.time.Instant
import java.util.UUID

data class TaskSearchParams(
    val page: PageRequest,
    val searchTerm: String? = null,
    val statusId: UUID? = null,
    val categoryId: UUID? = null,
    val assigneeId: UUID? = null,
    val priority: TaskPriority? = null,
    val type: TaskType? = null,
    val epicId: UUID? = null,
    val sprintId: UUID? = null,
    val unplanned: Boolean = false,
    val completedSince: Instant? = null,
    val onlyActive: Boolean = true,
    /** The first decides; the rest order what it leaves equal. */
    val sort: List<TaskSortOrder> = emptyList(),
)
