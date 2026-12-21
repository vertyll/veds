package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.UpdateCategoryCommand
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty

data class UpdateProjectCategoryRequest(
    @field:NotBlank(message = "validation.project.color_required")
    val color: String = "",
    @field:NotEmpty(message = "validation.project.translations_required")
    val translations: List<@Valid TranslationDto> = emptyList(),
    val isActive: Boolean = true,
) {
    fun toCommand(): UpdateCategoryCommand =
        UpdateCategoryCommand(
            color = color,
            translations = translations.map { it.toDomain() }.toSet(),
            isActive = isActive,
        )
}
