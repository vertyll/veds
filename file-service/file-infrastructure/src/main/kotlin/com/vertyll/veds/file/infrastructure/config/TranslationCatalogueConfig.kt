package com.vertyll.veds.file.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translationCatalogue
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun fileTranslationCatalogue(): TranslationCatalogue = translationCatalogue(sourceService = "file-service", folder = "file")
}
