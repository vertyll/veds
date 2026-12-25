package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.Project
import java.time.Instant
import java.util.UUID

data class ProjectListItemResponse(
    val id: UUID,
    val name: String,
    val description: String?,
    val isActive: Boolean,
    val icon: ObjectReference?,
    val type: ObjectReference?,
    val memberCount: Int,
    val createdAt: Instant,
    val version: Long?,
    val permissions: Set<String> = emptySet(),
) {
    companion object {
        fun from(
            project: Project,
            memberCount: Int,
        ): ProjectListItemResponse =
            ProjectListItemResponse(
                id = project.id,
                name = project.name,
                description = project.description,
                isActive = project.isActive,
                icon = ObjectReference.ofNullable(project.iconFileId),
                type = ObjectReference.ofNullable(project.typeId),
                memberCount = memberCount,
                createdAt = project.createdAt,
                version = project.version,
            )
    }
}
