package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.UpdateCommentCommand
import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import jakarta.validation.constraints.NotBlank
import java.util.UUID

data class UpdateCommentRequest(
    @field:NotBlank(message = "validation.task.comment_content_required")
    val content: String = "",
    val attachmentIds: Set<UUID> = emptySet(),
    val visibility: CommentVisibility? = null,
) {
    fun toCommand(): UpdateCommentCommand = UpdateCommentCommand(content = content, attachmentIds = attachmentIds, visibility = visibility)
}
