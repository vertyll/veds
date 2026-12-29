package com.vertyll.veds.projectmanagement.project.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translationCatalogue
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun projectTranslationCatalogue(): TranslationCatalogue =
        translationCatalogue(sourceService = "project-management-service", folder = "project")
}
