package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectCategory
import com.vertyll.veds.projectmanagement.project.domain.model.resolveFor
import java.util.UUID

data class ProjectCategoryResponse(
    val id: UUID,
    val project: ObjectReference,
    val name: String,
    val language: String,
    val color: String,
    val isActive: Boolean,
    val translations: Set<TranslationResponse>,
    val version: Long?,
) {
    companion object {
        fun from(
            category: ProjectCategory,
            language: LanguageTag,
        ): ProjectCategoryResponse {
            val translation = category.translations.resolveFor(language)
            return ProjectCategoryResponse(
                id = category.id,
                project = ObjectReference(category.projectId),
                name = translation.name,
                language = translation.language.value,
                color = category.color,
                isActive = category.isActive,
                translations = category.translations.map(TranslationResponse::from).toSet(),
                version = category.version,
            )
        }
    }
}
