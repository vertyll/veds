package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.UpdateMemberRoleCommand
import com.vertyll.veds.projectmanagement.project.application.dto.ObjectReference

data class UpdateMemberRoleRequest(
    val role: ObjectReference,
) {
    fun toCommand(): UpdateMemberRoleCommand = UpdateMemberRoleCommand(roleId = role.id)
}
