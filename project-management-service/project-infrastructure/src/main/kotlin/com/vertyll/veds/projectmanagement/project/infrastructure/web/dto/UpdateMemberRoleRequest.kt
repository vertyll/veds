package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.UpdateMemberRoleCommand
import java.util.UUID

data class UpdateMemberRoleRequest(
    val roleId: UUID,
) {
    fun toCommand(): UpdateMemberRoleCommand = UpdateMemberRoleCommand(roleId = roleId)
}
