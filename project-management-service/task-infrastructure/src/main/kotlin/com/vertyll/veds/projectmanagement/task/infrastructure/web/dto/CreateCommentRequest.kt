package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.CreateCommentCommand
import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import jakarta.validation.constraints.NotBlank
import java.util.UUID

data class CreateCommentRequest(
    @field:NotBlank(message = "validation.task.comment_content_required")
    val content: String = "",
    val attachmentIds: Set<UUID> = emptySet(),
    val visibility: CommentVisibility = CommentVisibility.PROJECT,
) {
    fun toCommand(): CreateCommentCommand = CreateCommentCommand(content = content, attachmentIds = attachmentIds, visibility = visibility)
}
