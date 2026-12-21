package com.vertyll.veds.projectmanagement.task.application.port.inbound.query

import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogPageResponse
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogVisibility
import java.util.UUID

@Suppress("kotlin:S6517")
interface WorkLogQueryUseCase {
    fun getEntries(
        taskId: UUID,
        actorId: UUID,
        visibility: WorkLogVisibility,
        pageRequest: PageRequest,
    ): WorkLogPageResponse
}
