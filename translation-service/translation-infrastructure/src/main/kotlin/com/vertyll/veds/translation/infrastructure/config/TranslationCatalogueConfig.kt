package com.vertyll.veds.translation.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translationCatalogue
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun translationTranslationCatalogue(): TranslationCatalogue =
        translationCatalogue(sourceService = "translation-service", folder = "translation")
}
