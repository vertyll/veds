package com.vertyll.veds.projectmanagement.project.application.port.inbound.command

import com.vertyll.veds.projectmanagement.project.application.command.CreateStatusCommand
import com.vertyll.veds.projectmanagement.project.application.command.ReorderStatusesCommand
import com.vertyll.veds.projectmanagement.project.application.command.UpdateStatusCommand
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectStatusFormResponse
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import java.util.UUID

interface ProjectStatusCommandUseCase {
    fun createStatus(
        projectId: UUID,
        command: CreateStatusCommand,
        actorId: UUID,
        language: LanguageTag,
    ): ProjectStatusFormResponse

    fun updateStatus(
        projectId: UUID,
        statusId: UUID,
        command: UpdateStatusCommand,
        actorId: UUID,
        language: LanguageTag,
        version: Long? = null,
    ): ProjectStatusFormResponse

    /** Puts the project's statuses in the order given, which names each of them once. */
    fun reorderStatuses(
        projectId: UUID,
        command: ReorderStatusesCommand,
        actorId: UUID,
    )

    fun deleteStatus(
        projectId: UUID,
        statusId: UUID,
        actorId: UUID,
    )
}
