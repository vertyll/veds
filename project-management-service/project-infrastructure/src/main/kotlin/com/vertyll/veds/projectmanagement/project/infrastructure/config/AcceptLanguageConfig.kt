package com.vertyll.veds.projectmanagement.project.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.LocaleResolver
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver
import java.util.Locale

/**
 * The language of a request: the one its `Accept-Language` prefers among the supported ones, else the first of them.
 */
@Configuration
internal class AcceptLanguageConfig {
    @Bean
    fun localeResolver(properties: TranslationLanguagesProperties): LocaleResolver =
        AcceptHeaderLocaleResolver().apply {
            supportedLocales = properties.supportedLanguages.map(Locale::forLanguageTag)
            setDefaultLocale(supportedLocales.first())
        }
}
