package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectStatus
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.project.domain.model.resolveFor
import java.util.UUID

data class ProjectStatusResponse(
    val id: UUID,
    val projectId: UUID,
    val name: String,
    val nameLanguage: String,
    val color: String,
    val stage: StatusStage,
    val position: Int,
    val isActive: Boolean,
    val translations: Set<TranslationResponse>,
    val version: Long?,
) {
    companion object {
        fun from(
            status: ProjectStatus,
            language: LanguageTag,
        ): ProjectStatusResponse =
            ProjectStatusResponse(
                id = status.id,
                projectId = status.projectId,
                name = status.translations.resolveFor(language).name,
                nameLanguage =
                    status.translations
                        .resolveFor(language)
                        .language.value,
                color = status.color,
                stage = status.stage,
                position = status.position,
                isActive = status.isActive,
                translations = status.translations.map(TranslationResponse::from).toSet(),
                version = status.version,
            )
    }
}
