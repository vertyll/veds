package com.vertyll.veds.projectmanagement.task.application.command

import java.util.UUID

data class ChangeTaskAssigneesCommand(
    val assigneeIds: Set<UUID>,
)
