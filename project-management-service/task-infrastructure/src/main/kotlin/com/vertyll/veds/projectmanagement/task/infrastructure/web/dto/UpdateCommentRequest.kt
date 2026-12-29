package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.UpdateCommentCommand
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import jakarta.validation.constraints.NotBlank

data class UpdateCommentRequest(
    @field:NotBlank(message = "validation.task.commentContentRequired")
    val content: String = "",
    val attachments: Set<ObjectReference> = emptySet(),
    val visibility: CommentVisibility? = null,
) {
    fun toCommand(): UpdateCommentCommand =
        UpdateCommentCommand(content = content.trim(), attachmentIds = attachments.ids(), visibility = visibility)
}
