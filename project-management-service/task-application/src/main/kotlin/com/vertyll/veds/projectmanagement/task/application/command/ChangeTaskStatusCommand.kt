package com.vertyll.veds.projectmanagement.task.application.command

import java.util.UUID

data class ChangeTaskStatusCommand(
    val statusId: UUID?,
)
