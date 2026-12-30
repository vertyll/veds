package com.vertyll.veds.notification.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.translationCatalog
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogConfig {
    @Bean
    fun notificationTranslationCatalog(): TranslationCatalog =
        translationCatalog(sourceService = "notification-service", folder = "notification")
}
