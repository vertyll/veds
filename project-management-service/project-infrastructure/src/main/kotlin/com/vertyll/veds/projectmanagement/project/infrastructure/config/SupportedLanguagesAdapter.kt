package com.vertyll.veds.projectmanagement.project.infrastructure.config

import com.vertyll.veds.projectmanagement.project.application.port.outbound.SupportedLanguagesPort
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import org.springframework.stereotype.Component

@Component
internal class SupportedLanguagesAdapter(
    properties: TranslationLanguagesProperties,
) : SupportedLanguagesPort {
    private val languages: Set<LanguageTag> =
        properties.supportedLanguages
            .map { LanguageTag.of(it) }
            .toSet()
            .also { check(it.isNotEmpty()) { "application.translation.supported-languages must not be empty" } }

    override fun supported(): Set<LanguageTag> = languages
}
