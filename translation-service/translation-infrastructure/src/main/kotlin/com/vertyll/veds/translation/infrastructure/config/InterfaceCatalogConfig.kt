package com.vertyll.veds.translation.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.translationCatalog
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

private const val LEGAL_TEXTS = "interface.legal."

/**
 * The texts of the web interface: its labels, titles and hints, which belong to no service.
 *
 * The terms and the privacy policy are locked: their wording and their date change only together, in the code.
 */
@Configuration
internal class InterfaceCatalogConfig {
    @Bean
    fun interfaceTranslationCatalog(): TranslationCatalog =
        translationCatalog(sourceService = "interface", folder = "interface") { it.startsWith(LEGAL_TEXTS) }
}
