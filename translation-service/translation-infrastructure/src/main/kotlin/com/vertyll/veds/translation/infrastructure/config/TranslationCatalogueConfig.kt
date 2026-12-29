package com.vertyll.veds.translation.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun translationTranslationCatalogue(): TranslationCatalogue =
        translations("translation-service") {
            key("common.versionMismatch") {
                pl("Ktoś zmienił te dane w międzyczasie. Odśwież i spróbuj ponownie.")
                en("Somebody changed this in the meantime. Refresh and try again.")
            }
            key("common.languageNotSupported") {
                pl("Język {language} nie jest obsługiwany.")
                en("Language {language} is not supported.")
            }
            key("common.accessDenied") {
                pl("Nie masz uprawnień do tej operacji.")
                en("You are not allowed to perform this action.")
            }
            key("common.csrfTokenInvalid") {
                pl("Nie udało się potwierdzić, że to żądanie pochodzi z tej strony. Odśwież stronę i spróbuj ponownie.")
                en("This request could not be confirmed as coming from this page. Refresh the page and try again.")
            }
            key("common.notAuthenticated") {
                pl("Nie jesteś zalogowany.")
                en("You are not signed in.")
            }
            key("common.tokenClaimMissing") {
                pl("Token nie zawiera wymaganych danych.")
                en("The token is missing required claims.")
            }
            key("common.notFound") {
                pl("Nie znaleziono.")
                en("Not found.")
            }
            key("common.validationFailed") {
                pl("Formularz zawiera błędy.")
                en("The form contains errors.")
            }
            key("common.unexpectedError") {
                pl("Coś poszło nie tak.")
                en("Something went wrong.")
            }
            key("common.serviceUnavailable") {
                pl("Ta część serwisu jest chwilowo niedostępna. Spróbuj ponownie za chwilę.")
                en("This part of the service is unavailable at the moment. Try again in a while.")
            }
            key("common.invalidValue") {
                pl("Nieprawidłowa wartość.")
                en("Invalid value.")
            }
            key("translation.key.notFound") {
                pl("Nie znaleziono klucza.")
                en("Key not found.")
            }
            key("translation.key.ownedByAnotherService") {
                pl("Klucz należy do usługi {owner}.")
                en("This key belongs to {owner}.")
            }
            key("translation.key.locked") {
                pl("Tekstu {key} nie można zmienić.")
                en("The text {key} cannot be changed.")
            }
            key("translation.language.notFound") {
                pl("Nie znaleziono języka {language}.")
                en("Language {language} not found.")
            }
            key("translation.value.notFound") {
                pl("Nie znaleziono tłumaczenia.")
                en("Translation not found.")
            }
            key("translation.value.invalidIcuPattern") {
                pl("Nieprawidłowy wzorzec ICU: {reason}")
                en("Invalid ICU pattern: {reason}")
            }
            key("translation.value.unknownArguments") {
                pl("Nieznane parametry: {reason}.")
                en("Unknown placeholders: {reason}.")
            }
            key("translation.import.malformed") {
                pl("Nie udało się odczytać pliku.")
                en("The file could not be read.")
            }
            key("translation.import.wrongColumns") {
                pl("Pierwszy wiersz arkusza musi zawierać kolumny: {expected}.")
                en("The first row of the sheet must contain the columns: {expected}.")
            }
            key("translation.import.duplicateKey") {
                pl("Ten klucz jest w pliku więcej niż raz.")
                en("This key is in the file more than once.")
            }
            key("translation.import.rejected") {
                pl(
                    "Nic nie zaimportowano: plik ma {count, plural, one{# błąd} few{# błędy} " +
                        "many{# błędów} other{# błędu}}.",
                )
                en("Nothing was imported: the file has {count, plural, one{# error} other{# errors}}.")
            }
            key("validation.translation.valueRequired") {
                pl("Treść tłumaczenia jest wymagana.")
                en("Translation text is required.")
            }
            key("validation.translation.keyRequired") {
                pl("Klucz jest wymagany.")
                en("Key is required.")
            }
            key("validation.translation.sourceServiceRequired") {
                pl("Nazwa usługi jest wymagana.")
                en("Source service is required.")
            }
            key("validation.translation.entriesRequired") {
                pl("Katalog jest pusty.")
                en("The catalogue is empty.")
            }
            key("validation.translation.defaultValuesRequired") {
                pl("Brak wartości domyślnych.")
                en("No default values were supplied.")
            }
        }
}
