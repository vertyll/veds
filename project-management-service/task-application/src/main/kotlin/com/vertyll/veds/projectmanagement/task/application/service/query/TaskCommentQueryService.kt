package com.vertyll.veds.projectmanagement.task.application.service.query

import com.vertyll.veds.projectmanagement.task.application.dto.TaskCommentResponse
import com.vertyll.veds.projectmanagement.task.application.port.inbound.query.TaskCommentQueryUseCase
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskQueryPort
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import java.util.UUID

class TaskCommentQueryService(
    private val queryPort: TaskQueryPort,
    private val authorization: TaskAuthorizationService,
) : TaskCommentQueryUseCase {
    override fun getComments(
        taskId: UUID,
        actorId: UUID,
    ): List<TaskCommentResponse> {
        val task = authorization.requireTaskPermission(taskId, actorId, TaskPermission.VIEW_TASKS)
        return queryPort.findComments(taskId, authorization.readerOf(task.projectId, actorId))
    }
}
