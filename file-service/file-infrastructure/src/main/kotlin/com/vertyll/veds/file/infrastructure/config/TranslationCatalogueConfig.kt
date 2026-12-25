package com.vertyll.veds.file.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun fileTranslationCatalogue(): TranslationCatalogue =
        translations("file-service") {
            key("file.notFound") {
                pl("Nie znaleziono pliku.")
                en("File not found.")
            }
            key("file.notAvailable") {
                pl("Plik nie jest jeszcze dostępny.")
                en("This file is not available yet.")
            }
            key("file.contentTypeNotAllowed") {
                pl("Ten typ pliku nie jest dozwolony tutaj.")
                en("This file type is not allowed here.")
            }
            key("file.tooLarge") {
                pl("Plik jest za duży.")
                en("The file is too large.")
            }
            key("file.uploadNotPending") {
                pl("Ten plik został już przesłany.")
                en("This upload was already completed.")
            }
            key("file.objectMissingInStorage") {
                pl("Przesyłanie nie zostało zakończone.")
                en("The upload did not finish.")
            }
            key("validation.file.nameRequired") {
                pl("Nazwa pliku jest wymagana.")
                en("A file name is required.")
            }
            key("validation.file.contentTypeRequired") {
                pl("Typ pliku jest wymagany.")
                en("A content type is required.")
            }
            key("validation.file.sizePositive") {
                pl("Rozmiar pliku musi być dodatni.")
                en("The file size must be positive.")
            }
        }
}
