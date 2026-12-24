package com.vertyll.veds.projectmanagement.project.application.command

import java.util.UUID

data class ReorderStatusesCommand(
    val statusIds: List<UUID>,
)
