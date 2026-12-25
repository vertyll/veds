package com.vertyll.veds.projectmanagement.task.application.dto

/** One page of a task's work log, and the time of all of it. */
data class WorkLogPageResponse(
    val entries: PagedResponse<WorkLogEntryResponse>,
    val totalMinutes: Int,
)
