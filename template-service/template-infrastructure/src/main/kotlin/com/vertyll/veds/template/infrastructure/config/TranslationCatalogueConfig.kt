package com.vertyll.veds.template.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translationCatalogue
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun templateTranslationCatalogue(): TranslationCatalogue = translationCatalogue(sourceService = "template-service", folder = "template")
}
