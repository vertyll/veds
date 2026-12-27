package com.vertyll.veds.projectmanagement.task.application.port.inbound.query

import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogPage
import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogVisibility
import com.vertyll.veds.sharedpaging.PageRequest
import java.util.UUID

@Suppress("kotlin:S6517")
interface WorkLogQueryUseCase {
    fun getEntries(
        taskId: UUID,
        actorId: UUID,
        visibility: WorkLogVisibility,
        pageRequest: PageRequest,
    ): WorkLogPage
}
