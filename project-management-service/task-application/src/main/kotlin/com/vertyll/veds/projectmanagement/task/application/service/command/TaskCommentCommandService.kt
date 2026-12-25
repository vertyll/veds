package com.vertyll.veds.projectmanagement.task.application.service.command

import com.vertyll.veds.projectmanagement.task.application.command.CreateCommentCommand
import com.vertyll.veds.projectmanagement.task.application.command.UpdateCommentCommand
import com.vertyll.veds.projectmanagement.task.application.dto.Actor
import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.application.dto.TaskCommentResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskUserView
import com.vertyll.veds.projectmanagement.task.application.port.inbound.command.TaskCommentCommandUseCase
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskEventPublisherPort
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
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
        requireWritableVisibility(taskId = taskId, actorId = actor.id, visibility = command.visibility)

        userDirectory.save(actor.toUserRef())

        val comment =
            commentRepository.save(
                TaskComment.create(
                    taskId = taskId,
                    authorId = actor.id,
                    content = command.content,
                    visibility = command.visibility,
                    attachmentIds = command.attachmentIds,
                ),
            )

        eventPublisher.publishCommentAdded(
            taskId = taskId,
            projectId = task.projectId,
            commentId = comment.id,
            authorId = actor.id,
            excerpt = comment.excerptForEveryone(),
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

        val task = authorization.requireTaskPermission(taskId = comment.taskId, actorId = actor.id, permission = TaskPermission.COMMENT)
        requireReadable(comment = comment, projectId = task.projectId, actorId = actor.id)

        if (!comment.isAuthoredBy(actor.id)) {
            throw ApiException(TaskError.COMMENT_NOT_AUTHORED_BY_CALLER, mapOf(COMMENT_ID_PARAM to commentId.toString()))
        }

        VersionGuard.requireMatch(currentVersion = comment.version, expectedVersion = version) { ApiException(TaskError.VERSION_MISMATCH) }

        val visibility = command.visibility ?: comment.visibility
        if (visibility != comment.visibility) {
            requireWritableVisibility(taskId = comment.taskId, actorId = actor.id, visibility = visibility)
        }

        val edited = commentRepository.save(comment.editedBy(actor.id, command.content, command.attachmentIds, visibility))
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
        requireReadable(comment = comment, projectId = task.projectId, actorId = actor.id)
        val moderator =
            authorization
                .effectivePermissions(projectId = task.projectId, actorId = actor.id)
                .contains(TaskPermission.MANAGE_TASKS)

        if (!comment.isAuthoredBy(actor.id) && !moderator) {
            throw ApiException(TaskError.COMMENT_NOT_AUTHORED_BY_CALLER, mapOf(COMMENT_ID_PARAM to commentId.toString()))
        }

        commentRepository.delete(commentId)
    }

    private fun requireReadable(
        comment: TaskComment,
        projectId: UUID,
        actorId: UUID,
    ) {
        if (!comment.isReadableBy(actorId, authorization.readerOf(projectId, actorId).seesTeamComments)) {
            throw ApiException(TaskError.COMMENT_NOT_FOUND, mapOf(COMMENT_ID_PARAM to comment.id.toString()))
        }
    }

    private fun requireWritableVisibility(
        taskId: UUID,
        actorId: UUID,
        visibility: CommentVisibility,
    ) {
        if (visibility == CommentVisibility.TEAM) {
            authorization.requireTaskPermission(taskId, actorId, TaskPermission.VIEW_TEAM_COMMENTS)
        }
    }

    private fun TaskComment.excerptForEveryone(): String = if (visibility == CommentVisibility.TEAM) "" else content.take(EXCERPT_LENGTH)

    private fun TaskComment.toResponse(actor: Actor) =
        TaskCommentResponse(
            id = id,
            task = ObjectReference(taskId),
            author =
                TaskUserView(
                    id = actor.id,
                    displayName = actor.toUserRef().displayName,
                    avatar = null,
                ),
            content = content,
            attachments = attachmentIds.map(::ObjectReference),
            visibility = visibility,
            createdAt = createdAt,
            updatedAt = updatedAt,
            version = version,
        )

    private companion object {
        private const val EXCERPT_LENGTH = 120
    }
}
