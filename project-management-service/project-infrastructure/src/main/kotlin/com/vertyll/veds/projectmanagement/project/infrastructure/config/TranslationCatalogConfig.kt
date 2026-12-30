package com.vertyll.veds.projectmanagement.project.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.translationCatalog
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogConfig {
    @Bean
    fun projectTranslationCatalog(): TranslationCatalog =
        translationCatalog(sourceService = "project-management-service", folder = "project")
}
