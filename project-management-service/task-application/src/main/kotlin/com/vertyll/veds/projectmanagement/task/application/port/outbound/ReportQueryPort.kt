package com.vertyll.veds.projectmanagement.task.application.port.outbound

import com.vertyll.veds.projectmanagement.task.application.dto.PersonDay
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectTimeFilter
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectWorkLogEntry
import com.vertyll.veds.projectmanagement.task.application.dto.ReportedTask
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.PageResult
import com.vertyll.veds.projectmanagement.task.domain.model.TaskReader
import java.util.UUID

interface ReportQueryPort {
    fun findReportedTasks(
        projectId: UUID,
        reader: TaskReader,
    ): List<ReportedTask>

    fun findProjectWorkLog(
        projectId: UUID,
        reader: TaskReader,
        readsHidden: Boolean,
        filter: ProjectTimeFilter,
        pageRequest: PageRequest,
    ): PageResult<ProjectWorkLogEntry>

    fun findTimeByPersonAndDay(
        projectId: UUID,
        reader: TaskReader,
        readsHidden: Boolean,
        filter: ProjectTimeFilter,
    ): List<PersonDay>
}
