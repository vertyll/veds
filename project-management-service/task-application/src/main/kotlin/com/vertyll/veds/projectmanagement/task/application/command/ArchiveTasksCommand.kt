package com.vertyll.veds.projectmanagement.task.application.command

import java.util.UUID

data class ArchiveTasksCommand(
    val taskIds: Set<UUID>,
)
