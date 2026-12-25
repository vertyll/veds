package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.ChangeTaskStatusCommand
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference

data class ChangeTaskStatusRequest(
    val status: ObjectReference? = null,
) {
    fun toCommand(): ChangeTaskStatusCommand = ChangeTaskStatusCommand(statusId = status?.id)
}
