package com.vertyll.veds.projectmanagement.task.application.service.command

import com.vertyll.veds.projectmanagement.task.application.command.LinkTasksCommand
import com.vertyll.veds.projectmanagement.task.application.port.inbound.command.TaskLinkCommandUseCase
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.TaskLink
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskLinkRepository
import com.vertyll.veds.sharederror.ApiException
import java.util.UUID

class TaskLinkCommandService(
    private val linkRepository: TaskLinkRepository,
    private val authorization: TaskAuthorizationService,
) : TaskLinkCommandUseCase {
    override fun linkTasks(
        sourceTaskId: UUID,
        command: LinkTasksCommand,
        actorId: UUID,
    ) {
        val source = authorization.requireTaskPermission(sourceTaskId, actorId, TaskPermission.MANAGE_TASKS)
        val target = authorization.requireTaskPermission(command.targetTaskId, actorId, TaskPermission.VIEW_TASKS)
        if (source.id == target.id || source.projectId != target.projectId) {
            throw ApiException(TaskError.LINK_NOT_ALLOWED, mapOf("targetTaskId" to target.id.toString()))
        }

        val exists =
            linkRepository.findAllByTaskId(source.id).any { link ->
                link.type == command.type && setOf(link.sourceId, link.targetId) == setOf(source.id, target.id)
            }
        if (exists) {
            throw ApiException(TaskError.LINK_EXISTS, mapOf("targetTaskId" to target.id.toString()))
        }
        linkRepository.save(TaskLink(sourceId = source.id, targetId = target.id, type = command.type))
    }

    override fun unlinkTasks(
        linkId: UUID,
        actorId: UUID,
    ) {
        val link = linkRepository.findById(linkId) ?: throw ApiException(TaskError.LINK_NOT_FOUND, mapOf("linkId" to linkId.toString()))
        authorization.requireTaskPermission(link.sourceId, actorId, TaskPermission.MANAGE_TASKS)
        linkRepository.delete(linkId)
    }
}
