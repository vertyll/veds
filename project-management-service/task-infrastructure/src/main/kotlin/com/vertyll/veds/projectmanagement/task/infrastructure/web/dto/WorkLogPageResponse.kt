package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogEntryResponse
import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogPage
import com.vertyll.veds.shared.web.paging.PagedResponse

/** One page of a task's work log, and the time of all of it. */
data class WorkLogPageResponse(
    val entries: PagedResponse<WorkLogEntryResponse>,
    val totalMinutes: Int,
) {
    companion object {
        fun from(page: WorkLogPage): WorkLogPageResponse = WorkLogPageResponse(PagedResponse.of(page.entries), page.totalMinutes)
    }
}
