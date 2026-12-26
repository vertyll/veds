package com.vertyll.veds.projectmanagement.task.domain.model

import java.time.Instant
import java.util.UUID

data class TaskSearchCriteria(
    val projectId: UUID,
    val reader: TaskReader,
    val searchTerm: String? = null,
    val statusId: UUID? = null,
    val categoryId: UUID? = null,
    val assigneeId: UUID? = null,
    val priority: TaskPriority? = null,
    val type: TaskType? = null,
    val epicId: UUID? = null,
    val sprintId: UUID? = null,
    /** Only tasks in no sprint. */
    val unplanned: Boolean = false,
    /** Only tasks not finished, or finished since then. */
    val completedSince: Instant? = null,
    val onlyActive: Boolean = true,
    /** The first decides; the rest order what it leaves equal. */
    val sort: List<TaskSortOrder> = emptyList(),
)
