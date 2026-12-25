package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectMember
import com.vertyll.veds.projectmanagement.project.domain.model.UserRef
import java.time.Instant
import java.util.UUID

data class ProjectMemberResponse(
    val id: UUID,
    val project: ObjectReference,
    val user: ProjectMemberUserResponse,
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
                project = ObjectReference(member.projectId),
                user =
                    ProjectMemberUserResponse(
                        id = member.userId,
                        email = user.email,
                        displayName = user.displayName,
                        avatar = ObjectReference.ofNullable(user.avatarFileId),
                    ),
                role = role,
                assignedAt = member.assignedAt,
                version = member.version,
            )
    }
}
