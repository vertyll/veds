package com.vertyll.veds.projectmanagement.project.application.command

import java.util.UUID

data class InviteMemberCommand(
    val email: String,
    val roleId: UUID?,
)
