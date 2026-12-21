package com.vertyll.veds.projectmanagement.task.application.service.command

import com.vertyll.veds.projectmanagement.task.application.command.CreateCommentCommand
import com.vertyll.veds.projectmanagement.task.application.command.UpdateCommentCommand
import com.vertyll.veds.projectmanagement.task.application.dto.Actor
import com.vertyll.veds.projectmanagement.task.application.dto.TaskCommentResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskUserView
import com.vertyll.veds.projectmanagement.task.application.port.inbound.command.TaskCommentCommandUseCase
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskEventPublisherPort
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.TaskComment
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.model.VersionGuard
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskCommentRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.UserDirectoryRepository
import com.vertyll.veds.sharederror.ApiException
import java.util.UUID

private const val COMMENT_ID_PARAM = "commentId"

class TaskCommentCommandService(
    private val commentRepository: TaskCommentRepository,
    private val userDirectory: UserDirectoryRepository,
    private val authorization: TaskAuthorizationService,
    private val eventPublisher: TaskEventPublisherPort,
) : TaskCommentCommandUseCase {
    override fun addComment(
        taskId: UUID,
        command: CreateCommentCommand,
        actor: Actor,
    ): TaskCommentResponse {
        val task = authorization.requireTaskPermission(taskId, actor.id, TaskPermission.COMMENT)

        userDirectory.save(actor.toUserRef())

        val comment =
            commentRepository.save(
                TaskComment.create(
                    taskId = taskId,
                    authorId = actor.id,
                    content = command.content,
                    attachmentIds = command.attachmentIds,
                ),
            )

        eventPublisher.publishCommentAdded(
            taskId = taskId,
            projectId = task.projectId,
            commentId = comment.id,
            authorId = actor.id,
            excerpt = comment.content.take(EXCERPT_LENGTH),
        )

        return comment.toResponse(actor)
    }

    override fun editComment(
        commentId: UUID,
        command: UpdateCommentCommand,
        actor: Actor,
        version: Long?,
    ): TaskCommentResponse {
        val comment =
            commentRepository.findById(commentId)
                ?: throw ApiException(TaskError.COMMENT_NOT_FOUND, mapOf(COMMENT_ID_PARAM to commentId.toString()))

        authorization.requireTaskPermission(taskId = comment.taskId, actorId = actor.id, permission = TaskPermission.COMMENT)

        if (!comment.isAuthoredBy(actor.id)) {
            throw ApiException(TaskError.COMMENT_NOT_AUTHORED_BY_CALLER, mapOf(COMMENT_ID_PARAM to commentId.toString()))
        }

        VersionGuard.requireMatch(currentVersion = comment.version, expectedVersion = version) { ApiException(TaskError.VERSION_MISMATCH) }

        val edited = commentRepository.save(comment.editedBy(actor.id, command.content))
        return edited.toResponse(actor)
    }

    override fun deleteComment(
        commentId: UUID,
        actor: Actor,
    ) {
        val comment =
            commentRepository.findById(commentId)
                ?: throw ApiException(TaskError.COMMENT_NOT_FOUND, mapOf(COMMENT_ID_PARAM to commentId.toString()))

        val task = authorization.requireTaskPermission(taskId = comment.taskId, actorId = actor.id, permission = TaskPermission.COMMENT)
        val moderator =
            authorization
                .effectivePermissions(projectId = task.projectId, actorId = actor.id)
                .contains(TaskPermission.MANAGE_TASKS)

        if (!comment.isAuthoredBy(actor.id) && !moderator) {
            throw ApiException(TaskError.COMMENT_NOT_AUTHORED_BY_CALLER, mapOf(COMMENT_ID_PARAM to commentId.toString()))
        }

        commentRepository.delete(commentId)
    }

    private fun TaskComment.toResponse(actor: Actor) =
        TaskCommentResponse(
            id = id,
            taskId = taskId,
            author =
                TaskUserView(
                    id = actor.id,
                    displayName = actor.toUserRef().displayName,
                    avatarFileId = null,
                ),
            content = content,
            attachmentIds = attachmentIds,
            createdAt = createdAt,
            updatedAt = updatedAt,
            version = version,
        )

    private companion object {
        private const val EXCERPT_LENGTH = 120
    }
}
