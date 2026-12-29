package com.vertyll.veds.projectmanagement.task.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translationCatalogue
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TaskTranslationCatalogueConfig {
    @Bean
    fun taskTranslationCatalogue(): TranslationCatalogue =
        translationCatalogue(sourceService = "project-management-service", folder = "task")
}
