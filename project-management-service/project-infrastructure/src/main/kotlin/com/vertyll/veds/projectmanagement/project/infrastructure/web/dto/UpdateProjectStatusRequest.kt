package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.UpdateStatusCommand
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull

data class UpdateProjectStatusRequest(
    @field:NotBlank(message = "validation.project.color_required")
    val color: String = "",
    @field:NotNull(message = "validation.project.status_stage_required")
    val stage: StatusStage? = null,
    @field:NotEmpty(message = "validation.project.translations_required")
    val translations: List<@Valid TranslationDto> = emptyList(),
    val isActive: Boolean = true,
) {
    fun toCommand(): UpdateStatusCommand =
        UpdateStatusCommand(
            color = color,
            stage = requireNotNull(stage),
            translations = translations.map { it.toDomain() }.toSet(),
            isActive = isActive,
        )
}
