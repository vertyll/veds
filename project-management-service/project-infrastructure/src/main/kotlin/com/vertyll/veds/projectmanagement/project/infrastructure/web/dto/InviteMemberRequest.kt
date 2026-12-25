package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.InviteMemberCommand
import com.vertyll.veds.projectmanagement.project.application.dto.ObjectReference
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class InviteMemberRequest(
    @field:NotBlank(message = "validation.project.inviteeEmailRequired")
    @field:Email(message = "validation.project.inviteeEmailInvalid")
    val email: String = "",
    val role: ObjectReference? = null,
) {
    fun toCommand(): InviteMemberCommand = InviteMemberCommand(email = email, roleId = role?.id)
}
