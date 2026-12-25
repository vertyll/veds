package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectMember
import com.vertyll.veds.projectmanagement.project.domain.model.UserRef
import java.time.Instant
import java.util.UUID

data class ProjectMemberResponse(
    val id: UUID,
    val projectId: UUID,
    val userId: UUID,
    val email: String,
    val displayName: String,
    val avatarFileId: UUID?,
    val role: ProjectMemberRoleResponse,
    val assignedAt: Instant,
    val version: Long?,
) {
    companion object {
        fun from(
            member: ProjectMember,
            user: UserRef,
            role: ProjectMemberRoleResponse,
        ): ProjectMemberResponse =
            ProjectMemberResponse(
                id = member.id,
                projectId = member.projectId,
                userId = member.userId,
                email = user.email,
                displayName = user.displayName,
                avatarFileId = user.avatarFileId,
                role = role,
                assignedAt = member.assignedAt,
                version = member.version,
            )
    }
}
