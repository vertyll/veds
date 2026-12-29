package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.CreateCommentCommand
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import jakarta.validation.constraints.NotBlank

data class CreateCommentRequest(
    @field:NotBlank(message = "validation.task.commentContentRequired")
    val content: String = "",
    val attachments: Set<ObjectReference> = emptySet(),
    val visibility: CommentVisibility = CommentVisibility.PROJECT,
) {
    fun toCommand(): CreateCommentCommand =
        CreateCommentCommand(content = content.trim(), attachmentIds = attachments.ids(), visibility = visibility)
}
