package com.vertyll.veds.translation.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.translationCatalog
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogConfig {
    @Bean
    fun translationTranslationCatalog(): TranslationCatalog =
        translationCatalog(sourceService = "translation-service", folder = "translation")
}
