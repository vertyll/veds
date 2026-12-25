package com.vertyll.veds.projectmanagement.project.application.service.command

import com.vertyll.veds.projectmanagement.project.application.command.CreateStatusCommand
import com.vertyll.veds.projectmanagement.project.application.command.ReorderStatusesCommand
import com.vertyll.veds.projectmanagement.project.application.command.UpdateStatusCommand
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectStatusFormResponse
import com.vertyll.veds.projectmanagement.project.application.port.inbound.command.ProjectStatusCommandUseCase
import com.vertyll.veds.projectmanagement.project.application.port.outbound.ProjectEventPublisherPort
import com.vertyll.veds.projectmanagement.project.application.port.outbound.ProjectModuleEventPort
import com.vertyll.veds.projectmanagement.project.application.service.ProjectAuthorizationService
import com.vertyll.veds.projectmanagement.project.application.service.TranslationCompletenessValidator
import com.vertyll.veds.projectmanagement.project.domain.error.ProjectError
import com.vertyll.veds.projectmanagement.project.domain.event.ProjectModuleEvent
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectPermission
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectStatus
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.project.domain.model.VersionGuard
import com.vertyll.veds.projectmanagement.project.domain.model.names
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectStatusRepository
import com.vertyll.veds.sharederror.ApiException
import java.util.UUID

class ProjectStatusCommandService(
    private val statusRepository: ProjectStatusRepository,
    private val authorization: ProjectAuthorizationService,
    private val eventPublisher: ProjectEventPublisherPort,
    private val moduleEvents: ProjectModuleEventPort,
    private val translationCompleteness: TranslationCompletenessValidator,
) : ProjectStatusCommandUseCase {
    override fun createStatus(
        projectId: UUID,
        command: CreateStatusCommand,
        actorId: UUID,
        language: LanguageTag,
    ): ProjectStatusFormResponse {
        authorization.requirePermission(projectId, actorId, ProjectPermission.EDIT_PROJECT)
        translationCompleteness.validate(command.translations)

        val status =
            statusRepository.save(
                ProjectStatus.create(
                    projectId = projectId,
                    color = command.color,
                    stage = command.stage,
                    position = (statusRepository.findAllByProjectId(projectId).maxOfOrNull { it.position } ?: -1) + 1,
                    translations = command.translations,
                ),
            )

        eventPublisher.publishStatusChanged(
            projectId = projectId,
            statusId = status.id,
            names = status.translations.names(),
            color = status.color,
            removed = false,
        )

        return ProjectStatusFormResponse.from(status, language)
    }

    override fun updateStatus(
        projectId: UUID,
        statusId: UUID,
        command: UpdateStatusCommand,
        actorId: UUID,
        language: LanguageTag,
        version: Long?,
    ): ProjectStatusFormResponse {
        authorization.requirePermission(projectId, actorId, ProjectPermission.EDIT_PROJECT)
        translationCompleteness.validate(command.translations)

        val status = loadOwnedStatus(projectId, statusId)

        VersionGuard.requireMatch(currentVersion = status.version, expectedVersion = version) {
            ApiException(ProjectError.VERSION_MISMATCH)
        }

        val updated =
            statusRepository.save(
                status
                    .recolor(command.color)
                    .moveToStage(command.stage)
                    .retranslate(command.translations)
                    .let { if (command.isActive) it.activate() else it.deactivate() },
            )

        val completed = updated.stage == StatusStage.DONE
        if (completed != (status.stage == StatusStage.DONE)) {
            moduleEvents.publish(ProjectModuleEvent.StatusCompletionChanged(updated.id, completed))
        }

        eventPublisher.publishStatusChanged(
            projectId = projectId,
            statusId = updated.id,
            names = updated.translations.names(),
            color = updated.color,
            removed = !updated.isActive,
        )

        return ProjectStatusFormResponse.from(updated, language)
    }

    override fun reorderStatuses(
        projectId: UUID,
        command: ReorderStatusesCommand,
        actorId: UUID,
    ) {
        authorization.requirePermission(projectId, actorId, ProjectPermission.EDIT_PROJECT)

        val statuses = statusRepository.findAllByProjectId(projectId).associateBy { it.id }
        if (command.statusIds.size != statuses.size || command.statusIds.toSet() != statuses.keys) {
            throw ApiException(ProjectError.STATUS_ORDER_INCOMPLETE)
        }
        statusRepository.saveAll(command.statusIds.mapIndexed { position, id -> statuses.getValue(id).placeAt(position) })
    }

    override fun deleteStatus(
        projectId: UUID,
        statusId: UUID,
        actorId: UUID,
    ) {
        authorization.requirePermission(projectId, actorId, ProjectPermission.EDIT_PROJECT)

        val status = loadOwnedStatus(projectId, statusId)
        statusRepository.delete(status.id)
        moduleEvents.publish(ProjectModuleEvent.StatusRemoved(status.id))

        eventPublisher.publishStatusChanged(
            projectId = projectId,
            statusId = status.id,
            names = status.translations.names(),
            color = status.color,
            removed = true,
        )
    }

    private fun loadOwnedStatus(
        projectId: UUID,
        statusId: UUID,
    ): ProjectStatus {
        val status =
            statusRepository.findById(statusId)
                ?: throw ApiException(ProjectError.STATUS_NOT_FOUND)
        if (status.projectId != projectId) {
            throw ApiException(ProjectError.STATUS_NOT_FOUND)
        }
        return status
    }
}
