package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.CompleteSprintCommand
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference

data class CompleteSprintRequest(
    val nextSprint: ObjectReference? = null,
) {
    fun toCommand(): CompleteSprintCommand = CompleteSprintCommand(nextSprintId = nextSprint?.id)
}
