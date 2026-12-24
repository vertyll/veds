package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.ChangeTaskAssigneesCommand
import java.util.UUID

data class ChangeTaskAssigneesRequest(
    val assigneeIds: Set<UUID>,
) {
    fun toCommand(): ChangeTaskAssigneesCommand = ChangeTaskAssigneesCommand(assigneeIds = assigneeIds)
}
