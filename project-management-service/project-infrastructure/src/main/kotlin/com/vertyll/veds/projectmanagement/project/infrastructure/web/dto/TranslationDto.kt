package com.vertyll.veds.projectmanagement.project.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.Translation
import com.vertyll.veds.shared.web.http.trimmedOrNull
import jakarta.validation.constraints.NotBlank

data class TranslationDto(
    val language: String,
    @field:NotBlank(message = "validation.project.translationNameRequired")
    val name: String,
    val description: String? = null,
) {
    fun toDomain(): Translation =
        Translation(
            language = LanguageTag.of(language),
            name = name.trim(),
            description = description.trimmedOrNull(),
        )

    companion object {
        fun from(translation: Translation): TranslationDto =
            TranslationDto(
                language = translation.language.value,
                name = translation.name,
                description = translation.description,
            )
    }
}
