package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectRole
import java.util.UUID

/** The role a member holds, with its name and the [language] that name is in. */
data class ProjectMemberRoleResponse(
    val id: UUID,
    val code: String,
    val name: String,
    val language: String,
    val permissions: Set<String>,
) {
    companion object {
        fun from(
            role: ProjectRole,
            language: LanguageTag,
        ): ProjectMemberRoleResponse {
            val translation = role.translationFor(language)
            return ProjectMemberRoleResponse(
                id = role.id,
                code = role.code.value,
                name = translation.name,
                language = translation.language.value,
                permissions = role.permissions,
            )
        }
    }
}
