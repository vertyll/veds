package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.sharedpaging.PageResult
import java.time.Duration

/** One page of a task's work log, and the time of all of it. */
data class WorkLogPage(
    val entries: PageResult<WorkLogEntryResponse>,
    val totalDuration: Duration,
)
