package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectRole
import java.util.UUID

data class ProjectRoleResponse(
    val id: UUID,
    val code: String,
    val name: String,
    val language: String,
    val description: String?,
    val permissions: Set<String>,
    val isActive: Boolean,
    val version: Long?,
) {
    companion object {
        fun from(
            role: ProjectRole,
            language: LanguageTag,
        ): ProjectRoleResponse {
            val translation = role.translationFor(language)
            return ProjectRoleResponse(
                id = role.id,
                code = role.code.value,
                name = translation.name,
                language = translation.language.value,
                description = translation.description,
                permissions = role.permissions,
                isActive = role.isActive,
                version = role.version,
            )
        }
    }
}
