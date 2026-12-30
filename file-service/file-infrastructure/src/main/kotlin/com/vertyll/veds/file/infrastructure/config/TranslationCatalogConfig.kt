package com.vertyll.veds.file.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.translationCatalog
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogConfig {
    @Bean
    fun fileTranslationCatalog(): TranslationCatalog = translationCatalog(sourceService = "file-service", folder = "file")
}
