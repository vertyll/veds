package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.PlaceTaskCommand
import java.util.UUID

data class PlaceTaskRequest(
    val statusId: UUID? = null,
    val sprintId: UUID? = null,
    val beforeTaskId: UUID? = null,
) {
    fun toCommand(): PlaceTaskCommand = PlaceTaskCommand(statusId = statusId, sprintId = sprintId, beforeTaskId = beforeTaskId)
}
