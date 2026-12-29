package com.vertyll.veds.iam.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translationCatalogue
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun iamTranslationCatalogue(): TranslationCatalogue = translationCatalogue(sourceService = "iam-service", folder = "iam")
}
