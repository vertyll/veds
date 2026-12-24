package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.CompleteSprintCommand
import java.util.UUID

data class CompleteSprintRequest(
    val nextSprintId: UUID? = null,
) {
    fun toCommand(): CompleteSprintCommand = CompleteSprintCommand(nextSprintId = nextSprintId)
}
