package com.vertyll.veds.mail.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun mailTranslationCatalogue(): TranslationCatalogue =
        translations("mail-service") {
            key("mail.delivery.failed") {
                pl("Nie udało się wysłać wiadomości.")
                en("The message could not be sent.")
            }
            key("mail.template.unknown") {
                pl("Nieznana nazwa szablonu wiadomości.")
                en("Unknown message template name.")
            }
            key("validation.mail.recipientsRequired") {
                pl("Wymagany jest co najmniej jeden odbiorca.")
                en("At least one recipient is required.")
            }
            key("validation.mail.recipientEmailRequired") {
                pl("Adres odbiorcy jest wymagany.")
                en("The recipient address is required.")
            }
            key("validation.mail.templateNameRequired") {
                pl("Nazwa szablonu jest wymagana.")
                en("A template name is required.")
            }
        }
}
