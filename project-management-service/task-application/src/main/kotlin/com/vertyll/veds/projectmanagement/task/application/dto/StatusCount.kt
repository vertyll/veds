package com.vertyll.veds.projectmanagement.task.application.dto

/** [status] is null for the tasks in no status. */
data class StatusCount(
    val status: TaskStatusView?,
    val tasks: Int,
)
