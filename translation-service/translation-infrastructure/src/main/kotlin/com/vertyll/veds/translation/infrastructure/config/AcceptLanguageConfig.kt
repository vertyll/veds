package com.vertyll.veds.translation.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.LocaleResolver
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver
import java.util.Locale

/**
 * The language of a request: the one its `Accept-Language` prefers among those the application offers, else the default.
 */
@Configuration
internal class AcceptLanguageConfig {
    @Bean
    fun localeResolver(): LocaleResolver =
        AcceptHeaderLocaleResolver().apply {
            supportedLocales = LanguageSeeder.LANGUAGES.map { Locale.forLanguageTag(it.tag.value) }
            setDefaultLocale(
                Locale.forLanguageTag(
                    LanguageSeeder.LANGUAGES
                        .single { it.isDefault }
                        .tag.value,
                ),
            )
        }
}
