package com.vertyll.veds.projectmanagement.project.application.port.inbound.query

import com.vertyll.veds.projectmanagement.project.application.dto.PagedResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectDetailsResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectFormResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectListItemResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectSearchParams
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import java.util.UUID

interface ProjectQueryUseCase {
    fun getProject(
        projectId: UUID,
        actorId: UUID,
    ): ProjectResponse

    fun getProjectDetails(
        projectId: UUID,
        actorId: UUID,
        language: LanguageTag,
    ): ProjectDetailsResponse

    /** For whoever may edit the project. */
    fun getProjectForm(
        projectId: UUID,
        actorId: UUID,
        language: LanguageTag,
    ): ProjectFormResponse

    fun searchProjects(
        params: ProjectSearchParams,
        actorId: UUID,
    ): PagedResponse<ProjectListItemResponse>
}
