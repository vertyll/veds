package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectType
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectTypeCode
import java.util.UUID

data class ProjectTypeResponse(
    val id: UUID,
    val code: ProjectTypeCode,
    val name: String,
    val language: String,
    val description: String?,
    val isActive: Boolean,
    val version: Long?,
) {
    companion object {
        fun from(
            type: ProjectType,
            language: LanguageTag,
        ): ProjectTypeResponse {
            val translation = type.translationFor(language)
            return ProjectTypeResponse(
                id = type.id,
                code = type.code,
                name = translation.name,
                language = translation.language.value,
                description = translation.description,
                isActive = type.isActive,
                version = type.version,
            )
        }
    }
}
