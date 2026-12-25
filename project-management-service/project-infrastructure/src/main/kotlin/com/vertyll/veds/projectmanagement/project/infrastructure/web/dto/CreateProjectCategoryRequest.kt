package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.application.command.CreateCategoryCommand
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty

data class CreateProjectCategoryRequest(
    @field:NotBlank(message = "validation.project.colorRequired")
    val color: String = "",
    @field:NotEmpty(message = "validation.project.translationsRequired")
    val translations: List<@Valid TranslationDto> = emptyList(),
) {
    fun toCommand(): CreateCategoryCommand =
        CreateCategoryCommand(
            color = color,
            translations = translations.map { it.toDomain() }.toSet(),
        )
}
