package com.vertyll.veds.projectmanagement.project.application.port.inbound.query

import com.vertyll.veds.projectmanagement.project.application.dto.ProjectMemberResponse
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import java.util.UUID

interface ProjectMembershipQueryUseCase {
    fun getMembers(
        projectId: UUID,
        actorId: UUID,
        language: LanguageTag,
    ): List<ProjectMemberResponse>

    fun getEffectivePermissions(
        projectId: UUID,
        actorId: UUID,
    ): Set<String>
}
