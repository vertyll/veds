package com.vertyll.veds.projectmanagement.project.application

import com.vertyll.veds.projectmanagement.project.application.port.outbound.ProjectEventPublisherPort
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectInvitation
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectMember

internal open class RecordingEventPublisher : ProjectEventPublisherPort {
    val published = mutableListOf<String>()

    override fun publishMemberInvited(
        invitation: ProjectInvitation,
        projectName: String,
        sagaId: String?,
    ) {
        published += "MemberInvited(${invitation.projectId},${invitation.inviteeEmail})"
    }

    override fun publishMemberJoined(
        member: ProjectMember,
        roleCode: String,
    ) {
        published += "MemberJoined(${member.projectId},${member.userId},$roleCode)"
    }
}
