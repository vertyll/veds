package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.UpdateProjectCommand
import com.vertyll.veds.projectmanagement.project.domain.model.EstimationUnit
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.util.UUID

data class UpdateProjectRequest(
    @field:NotBlank(message = "validation.project.name_required")
    @field:Size(max = 255, message = "validation.project.name_too_long")
    val name: String = "",
    @field:Size(max = 5000, message = "validation.project.description_too_long")
    val description: String? = null,
    val typeId: UUID? = null,
    val iconFileId: UUID? = null,
    val hiddenWorkLogEnabled: Boolean = false,
    val workLogDescriptionRequired: Boolean = false,
    val estimationUnit: EstimationUnit = EstimationUnit.STORY_POINTS,
) {
    fun toCommand(): UpdateProjectCommand =
        UpdateProjectCommand(
            name = name,
            description = description,
            typeId = typeId,
            iconFileId = iconFileId,
            hiddenWorkLogEnabled = hiddenWorkLogEnabled,
            workLogDescriptionRequired = workLogDescriptionRequired,
            estimationUnit = estimationUnit,
        )
}
