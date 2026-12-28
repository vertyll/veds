package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.dto.PersonDay
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectWorkLog
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectWorkLogEntry
import com.vertyll.veds.shared.web.paging.PagedResponse
import java.time.Duration

/** One page of a project's time register, and the time of the whole period by person and day. */
data class ProjectWorkLogResponse(
    val entries: PagedResponse<ProjectWorkLogEntry>,
    val totalDuration: Duration,
    val days: List<PersonDay>,
) {
    companion object {
        fun from(workLog: ProjectWorkLog): ProjectWorkLogResponse =
            ProjectWorkLogResponse(PagedResponse.of(workLog.entries), workLog.totalDuration, workLog.days)
    }
}
