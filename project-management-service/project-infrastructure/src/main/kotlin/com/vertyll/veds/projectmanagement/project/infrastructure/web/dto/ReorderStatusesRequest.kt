package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.ReorderStatusesCommand
import jakarta.validation.constraints.NotEmpty
import java.util.UUID

data class ReorderStatusesRequest(
    @field:NotEmpty(message = "validation.project.statusOrderRequired")
    val statusIds: List<UUID> = emptyList(),
) {
    fun toCommand(): ReorderStatusesCommand = ReorderStatusesCommand(statusIds = statusIds)
}
