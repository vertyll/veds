package com.vertyll.veds.mail.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.translationCatalog
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogConfig {
    @Bean
    fun mailTranslationCatalog(): TranslationCatalog = translationCatalog(sourceService = "mail-service", folder = "mail")
}
