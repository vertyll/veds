package com.vertyll.veds.projectmanagement.task.application.port.inbound.query

import com.vertyll.veds.projectmanagement.task.application.dto.SprintBurndownResponse
import com.vertyll.veds.projectmanagement.task.application.dto.SprintResponse
import java.util.UUID

interface SprintQueryUseCase {
    fun getSprints(
        projectId: UUID,
        actorId: UUID,
    ): List<SprintResponse>

    fun getBurndown(
        sprintId: UUID,
        actorId: UUID,
    ): SprintBurndownResponse
}
