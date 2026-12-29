package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.CreateProjectCommand
import com.vertyll.veds.projectmanagement.project.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.project.domain.model.EstimationUnit
import com.vertyll.veds.shared.web.http.trimmedOrNull
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreateProjectRequest(
    @field:NotBlank(message = "validation.project.nameRequired")
    @field:Size(max = 255, message = "validation.project.nameTooLong")
    val name: String = "",
    @field:Size(max = 5000, message = "validation.project.descriptionTooLong")
    val description: String? = null,
    val type: ObjectReference? = null,
    val icon: ObjectReference? = null,
    val hiddenWorkLogEnabled: Boolean = false,
    val workLogDescriptionRequired: Boolean = false,
    val estimationUnit: EstimationUnit = EstimationUnit.STORY_POINTS,
) {
    fun toCommand(): CreateProjectCommand =
        CreateProjectCommand(
            name = name.trim(),
            description = description.trimmedOrNull(),
            typeId = type?.id,
            iconFileId = icon?.id,
            hiddenWorkLogEnabled = hiddenWorkLogEnabled,
            workLogDescriptionRequired = workLogDescriptionRequired,
            estimationUnit = estimationUnit,
        )
}
