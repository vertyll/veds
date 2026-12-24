package com.vertyll.veds.projectmanagement.task.application.dto

import java.util.UUID

/** [statusId] and its name are null for the tasks in no status. */
data class StatusCount(
    val statusId: UUID?,
    val name: String?,
    val color: String?,
    val tasks: Int,
)
