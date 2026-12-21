package com.vertyll.veds.projectmanagement.task.application.port.inbound.query

import com.vertyll.veds.projectmanagement.task.application.dto.TaskCommentResponse
import java.util.UUID

@Suppress("kotlin:S6517")
interface TaskCommentQueryUseCase {
    fun getComments(
        taskId: UUID,
        actorId: UUID,
    ): List<TaskCommentResponse>
}
