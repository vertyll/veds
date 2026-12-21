package com.vertyll.veds.projectmanagement.project.application.port.inbound.query

import com.vertyll.veds.projectmanagement.project.application.dto.ProjectCategoryResponse
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import java.util.UUID

@Suppress("kotlin:S6517")
interface ProjectCategoryQueryUseCase {
    fun getCategories(
        projectId: UUID,
        actorId: UUID,
        language: LanguageTag,
    ): List<ProjectCategoryResponse>
}
