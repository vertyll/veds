package com.vertyll.veds.mail.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translationCatalogue
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun mailTranslationCatalogue(): TranslationCatalogue = translationCatalogue(sourceService = "mail-service", folder = "mail")
}
