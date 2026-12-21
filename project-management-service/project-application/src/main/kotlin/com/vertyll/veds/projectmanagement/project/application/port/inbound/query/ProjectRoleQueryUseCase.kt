package com.vertyll.veds.projectmanagement.project.application.port.inbound.query

import com.vertyll.veds.projectmanagement.project.application.dto.ProjectRoleResponse
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import java.util.UUID

interface ProjectRoleQueryUseCase {
    fun getAllRoles(language: LanguageTag): List<ProjectRoleResponse>

    fun getRoleById(
        id: UUID,
        language: LanguageTag,
    ): ProjectRoleResponse
}
