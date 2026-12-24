package com.vertyll.veds.projectmanagement.task.application.command

import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import java.util.UUID

data class CreateCommentCommand(
    val content: String,
    val attachmentIds: Set<UUID>,
    val visibility: CommentVisibility,
)
