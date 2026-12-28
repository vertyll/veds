package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.sharedpaging.PageResult
import java.time.Duration

/** One page of a project's time register, and the time of the whole period by person and day. */
data class ProjectWorkLog(
    val entries: PageResult<ProjectWorkLogEntry>,
    val totalDuration: Duration,
    val days: List<PersonDay>,
)
