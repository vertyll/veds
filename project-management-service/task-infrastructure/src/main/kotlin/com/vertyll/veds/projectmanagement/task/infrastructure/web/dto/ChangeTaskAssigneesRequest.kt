package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.ChangeTaskAssigneesCommand
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference

data class ChangeTaskAssigneesRequest(
    val assignees: Set<ObjectReference>,
) {
    fun toCommand(): ChangeTaskAssigneesCommand = ChangeTaskAssigneesCommand(assigneeIds = assignees.ids())
}
