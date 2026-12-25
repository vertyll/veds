package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import java.time.Instant
import java.util.UUID

data class TaskCommentResponse(
    val id: UUID,
    val task: ObjectReference,
    val author: TaskUserView,
    val content: String,
    val attachments: List<ObjectReference>,
    val visibility: CommentVisibility,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long?,
)
