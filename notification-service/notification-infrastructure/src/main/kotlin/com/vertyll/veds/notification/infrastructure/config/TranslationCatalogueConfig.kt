package com.vertyll.veds.notification.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translationCatalogue
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun notificationTranslationCatalogue(): TranslationCatalogue =
        translationCatalogue(sourceService = "notification-service", folder = "notification")
}
