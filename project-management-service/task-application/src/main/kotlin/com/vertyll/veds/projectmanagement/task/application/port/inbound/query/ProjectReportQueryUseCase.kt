package com.vertyll.veds.projectmanagement.task.application.port.inbound.query

import com.vertyll.veds.projectmanagement.task.application.dto.ProjectSummaryResponse
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectTimeFilter
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectWorkLogResponse
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import java.util.UUID

interface ProjectReportQueryUseCase {
    fun getSummary(
        projectId: UUID,
        actorId: UUID,
        language: LanguageTag,
    ): ProjectSummaryResponse

    fun getWorkLog(
        projectId: UUID,
        actorId: UUID,
        filter: ProjectTimeFilter,
        pageRequest: PageRequest,
    ): ProjectWorkLogResponse
}
