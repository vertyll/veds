package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.PlaceTaskCommand
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference

data class PlaceTaskRequest(
    val status: ObjectReference? = null,
    val sprint: ObjectReference? = null,
    val before: ObjectReference? = null,
) {
    fun toCommand(): PlaceTaskCommand = PlaceTaskCommand(statusId = status?.id, sprintId = sprint?.id, beforeTaskId = before?.id)
}
