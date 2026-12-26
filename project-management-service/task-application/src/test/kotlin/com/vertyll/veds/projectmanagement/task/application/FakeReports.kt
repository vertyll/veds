package com.vertyll.veds.projectmanagement.task.application

import com.vertyll.veds.projectmanagement.task.application.dto.PersonDay
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectTimeFilter
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectWorkLogEntry
import com.vertyll.veds.projectmanagement.task.application.dto.ReportedTask
import com.vertyll.veds.projectmanagement.task.application.port.outbound.ReportQueryPort
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.PageResult
import com.vertyll.veds.projectmanagement.task.domain.model.TaskReader
import java.util.UUID

internal class FakeReports(
    private val tasks: List<ReportedTask> = emptyList(),
    private val days: List<PersonDay> = emptyList(),
) : ReportQueryPort {
    var readsHidden: Boolean? = null

    override fun findReportedTasks(
        projectId: UUID,
        reader: TaskReader,
    ) = tasks

    override fun findProjectWorkLog(
        projectId: UUID,
        reader: TaskReader,
        readsHidden: Boolean,
        filter: ProjectTimeFilter,
        pageRequest: PageRequest,
    ): PageResult<ProjectWorkLogEntry> {
        this.readsHidden = readsHidden
        return PageResult(content = emptyList(), offset = pageRequest.offset, limit = pageRequest.limit, totalElements = 0)
    }

    override fun findTimeByPersonAndDay(
        projectId: UUID,
        reader: TaskReader,
        readsHidden: Boolean,
        filter: ProjectTimeFilter,
    ) = days
}
