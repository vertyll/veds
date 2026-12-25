package com.vertyll.veds.translation.application.mapper

import com.vertyll.veds.translation.application.dto.TranslationValueResponse
import com.vertyll.veds.translation.domain.model.LanguageTag
import com.vertyll.veds.translation.domain.model.TranslationValue

internal object TranslationValueMapper {
    fun toResponse(value: TranslationValue): TranslationValueResponse =
        TranslationValueResponse(
            language = value.language.value,
            text = value.effectiveValue.orEmpty(),
            defaultText = value.defaultValue.orEmpty(),
            customized = value.isOverridden,
            overriddenDefault = if (value.isOutdated) value.overriddenDefault.orEmpty() else null,
            updatedAt = value.updatedAt,
            version = value.version,
        )

    /** For a language the key has nothing in yet. */
    fun emptyIn(language: LanguageTag): TranslationValueResponse =
        TranslationValueResponse(
            language = language.value,
            text = "",
            defaultText = "",
            customized = false,
            overriddenDefault = null,
            updatedAt = null,
            version = null,
        )
}
