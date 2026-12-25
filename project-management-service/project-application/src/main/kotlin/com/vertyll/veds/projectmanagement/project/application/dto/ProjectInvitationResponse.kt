package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.InvitationStatus
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectInvitation
import java.time.Instant
import java.util.UUID

data class ProjectInvitationResponse(
    val id: UUID,
    val project: ProjectReferenceResponse,
    val inviteeEmail: String,
    val inviter: ObjectReference,
    val role: ObjectReference,
    val status: InvitationStatus,
    val expiresAt: Instant,
    val createdAt: Instant,
    val version: Long?,
) {
    companion object {
        fun from(
            invitation: ProjectInvitation,
            projectName: String?,
        ): ProjectInvitationResponse =
            ProjectInvitationResponse(
                id = invitation.id,
                project = ProjectReferenceResponse(id = invitation.projectId, name = projectName),
                inviteeEmail = invitation.inviteeEmail,
                inviter = ObjectReference(invitation.inviterId),
                role = ObjectReference(invitation.roleId),
                status = invitation.status,
                expiresAt = invitation.expiresAt,
                createdAt = invitation.createdAt,
                version = invitation.version,
            )
    }
}
