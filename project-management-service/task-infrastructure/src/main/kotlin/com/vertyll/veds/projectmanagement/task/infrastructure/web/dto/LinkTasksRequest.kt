package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.LinkTasksCommand
import com.vertyll.veds.projectmanagement.task.domain.model.TaskLinkType
import jakarta.validation.constraints.NotNull
import java.util.UUID

data class LinkTasksRequest(
    @field:NotNull(message = "validation.task.link.target_required")
    val targetTaskId: UUID? = null,
    @field:NotNull(message = "validation.task.link.type_required")
    val type: TaskLinkType? = null,
) {
    fun toCommand(): LinkTasksCommand = LinkTasksCommand(targetTaskId = requireNotNull(targetTaskId), type = requireNotNull(type))
}
