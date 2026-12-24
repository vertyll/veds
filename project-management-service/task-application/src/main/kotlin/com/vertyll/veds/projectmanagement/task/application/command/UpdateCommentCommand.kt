package com.vertyll.veds.projectmanagement.task.application.command

import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import java.util.UUID

data class UpdateCommentCommand(
    val content: String,
    val attachmentIds: Set<UUID>,
    /** Null leaves it as it is, so that a caller who does not know of it cannot open a comment of the team to everybody. */
    val visibility: CommentVisibility?,
)
