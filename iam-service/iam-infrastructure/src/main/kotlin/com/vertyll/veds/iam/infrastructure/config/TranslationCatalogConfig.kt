package com.vertyll.veds.iam.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.translationCatalog
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogConfig {
    @Bean
    fun iamTranslationCatalog(): TranslationCatalog = translationCatalog(sourceService = "iam-service", folder = "iam")
}
