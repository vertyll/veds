package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.EstimationUnit
import com.vertyll.veds.projectmanagement.project.domain.model.Project
import java.time.Instant
import java.util.UUID

data class ProjectResponse(
    val id: UUID,
    val name: String,
    val description: String?,
    val isActive: Boolean,
    val type: ObjectReference?,
    val icon: ObjectReference?,
    val owner: ObjectReference,
    val hiddenWorkLogEnabled: Boolean,
    val workLogDescriptionRequired: Boolean,
    val estimationUnit: EstimationUnit,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long?,
    val permissions: Set<String> = emptySet(),
) {
    companion object {
        fun from(
            project: Project,
            permissions: Set<String> = emptySet(),
        ): ProjectResponse =
            ProjectResponse(
                id = project.id,
                name = project.name,
                description = project.description,
                isActive = project.isActive,
                type = ObjectReference.ofNullable(project.typeId),
                icon = ObjectReference.ofNullable(project.iconFileId),
                owner = ObjectReference(project.ownerId),
                hiddenWorkLogEnabled = project.hiddenWorkLogEnabled,
                workLogDescriptionRequired = project.workLogDescriptionRequired,
                estimationUnit = project.estimationUnit,
                createdAt = project.createdAt,
                updatedAt = project.updatedAt,
                version = project.version,
                permissions = permissions,
            )
    }
}
