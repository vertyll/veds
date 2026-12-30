package com.vertyll.veds.projectmanagement.task.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.translationCatalog
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TaskTranslationCatalogConfig {
    @Bean
    fun taskTranslationCatalog(): TranslationCatalog = translationCatalog(sourceService = "project-management-service", folder = "task")
}
