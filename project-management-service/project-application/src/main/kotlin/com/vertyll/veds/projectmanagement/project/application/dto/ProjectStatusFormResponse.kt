package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectStatus
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.project.domain.model.resolveFor
import java.util.UUID

/** What a form that edits the status is filled from: its texts in every language, beside those the reader reads. */
data class ProjectStatusFormResponse(
    val id: UUID,
    val project: ObjectReference,
    val name: String,
    val language: String,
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
        ): ProjectStatusFormResponse {
            val translation = status.translations.resolveFor(language)
            return ProjectStatusFormResponse(
                id = status.id,
                project = ObjectReference(status.projectId),
                name = translation.name,
                language = translation.language.value,
                color = status.color,
                stage = status.stage,
                position = status.position,
                isActive = status.isActive,
                translations = status.translations.map(TranslationResponse::from).toSet(),
                version = status.version,
            )
        }
    }
}
