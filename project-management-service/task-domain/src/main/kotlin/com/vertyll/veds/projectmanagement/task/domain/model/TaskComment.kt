@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.domain.model

import java.time.Instant
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

data class TaskComment(
    val id: UUID = Uuid.generateV7().toJavaUuid(),
    val taskId: UUID,
    val authorId: UUID,
    val content: String,
    val attachmentIds: Set<UUID> = emptySet(),
    val visibility: CommentVisibility,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val version: Long? = null,
) {
    init {
        require(content.isNotBlank()) { "comment content must not be blank" }
    }

    fun editedBy(
        editorId: UUID,
        newContent: String,
        newAttachmentIds: Set<UUID>,
        newVisibility: CommentVisibility = visibility,
    ): TaskComment {
        check(editorId == authorId) { "only the author may edit a comment" }
        return copy(
            content = newContent,
            attachmentIds = newAttachmentIds,
            visibility = newVisibility,
            updatedAt = Instant.now(),
        )
    }

    fun withoutAttachment(attachmentId: UUID): TaskComment =
        if (attachmentId in attachmentIds) {
            copy(attachmentIds = attachmentIds - attachmentId, updatedAt = Instant.now())
        } else {
            this
        }

    fun isAuthoredBy(userId: UUID): Boolean = authorId == userId

    fun isReadableBy(
        userId: UUID,
        seesTeamComments: Boolean,
    ): Boolean = visibility == CommentVisibility.PROJECT || seesTeamComments || isAuthoredBy(userId)

    companion object {
        fun create(
            taskId: UUID,
            authorId: UUID,
            content: String,
            visibility: CommentVisibility,
            attachmentIds: Set<UUID> = emptySet(),
        ): TaskComment =
            TaskComment(
                taskId = taskId,
                authorId = authorId,
                content = content,
                attachmentIds = attachmentIds,
                visibility = visibility,
            )
    }
}
