package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import java.time.Instant
import java.util.UUID

data class TaskCommentResponse(
    val id: UUID,
    val taskId: UUID,
    val author: TaskUserView,
    val content: String,
    val attachmentIds: Set<UUID>,
    val visibility: CommentVisibility,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long?,
)
