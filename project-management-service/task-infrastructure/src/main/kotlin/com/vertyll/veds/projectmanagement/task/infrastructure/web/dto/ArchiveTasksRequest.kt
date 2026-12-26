package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.ArchiveTasksCommand
import jakarta.validation.constraints.NotEmpty
import java.util.UUID

data class ArchiveTasksRequest(
    @field:NotEmpty(message = "validation.task.batchEmpty")
    val taskIds: Set<UUID> = emptySet(),
) {
    fun toCommand(): ArchiveTasksCommand = ArchiveTasksCommand(taskIds = taskIds)
}
