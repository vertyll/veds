package com.vertyll.veds.projectmanagement.project.application.port.outbound

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectInvitation
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectMember

interface ProjectEventPublisherPort {
    fun publishMemberInvited(
        invitation: ProjectInvitation,
        projectName: String,
        sagaId: String? = null,
    )

    fun publishMemberJoined(
        member: ProjectMember,
        roleCode: String,
    )
}
