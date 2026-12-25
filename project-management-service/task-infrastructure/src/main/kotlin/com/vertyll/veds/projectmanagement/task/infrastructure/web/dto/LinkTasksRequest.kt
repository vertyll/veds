package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.LinkTasksCommand
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.domain.model.TaskLinkType
import jakarta.validation.constraints.NotNull

data class LinkTasksRequest(
    @field:NotNull(message = "validation.task.link.targetRequired")
    val target: ObjectReference? = null,
    @field:NotNull(message = "validation.task.link.typeRequired")
    val type: TaskLinkType? = null,
) {
    fun toCommand(): LinkTasksCommand = LinkTasksCommand(targetTaskId = requireNotNull(target).id, type = requireNotNull(type))
}
