package com.vertyll.veds.iam.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun iamTranslationCatalogue(): TranslationCatalogue =
        translations("iam-service") {
            key("iam.user.notFound") {
                pl("Nie znaleziono użytkownika.")
                en("User not found.")
            }
            key("iam.user.versionMismatch") {
                pl("Ktoś zmienił te dane w międzyczasie. Odśwież i spróbuj ponownie.")
                en("Somebody changed this in the meantime. Refresh and try again.")
            }
            key("iam.role.notFound") {
                pl("Nie znaleziono roli.")
                en("Role not found.")
            }
            key("iam.role.alreadyExists") {
                pl("Rola o tej nazwie już istnieje.")
                en("A role with this name already exists.")
            }
            key("iam.role.isSystem") {
                pl("Tej roli nie można usunąć — należy do platformy.")
                en("This role belongs to the platform and cannot be deleted.")
            }
            key("iam.role.stillAssigned") {
                pl("Rola jest nadal przypisana użytkownikom.")
                en("The role is still assigned to users.")
            }
            key("iam.scope.unknown") {
                pl("Nie ma takiego zakresu.")
                en("There is no such scope.")
            }
            key("iam.permission.outOfScope") {
                pl("Tego uprawnienia nie można nadać roli o tym zakresie.")
                en("This permission cannot be held by a role in that scope.")
            }
            key("iam.role.lastUnrestricted") {
                pl("To ostatnia rola z pełnymi uprawnieniami — nie można jej odebrać ani usunąć.")
                en("This is the last role holding every permission; it cannot be removed.")
            }
            key("iam.permission.notFound") {
                pl("Nie znaleziono uprawnienia.")
                en("Permission not found.")
            }
            key("iam.role.defaultNotConfigured") {
                pl("Rola domyślna nie jest skonfigurowana.")
                en("The default role is not configured.")
            }
            key("validation.iam.emailInvalid") {
                pl("Nieprawidłowy adres e-mail.")
                en("Invalid e-mail address.")
            }
            key("validation.iam.firstNameRequired") {
                pl("Imię jest wymagane.")
                en("First name is required.")
            }
            key("validation.iam.languageInvalid") {
                pl("Nieprawidłowy znacznik języka.")
                en("Invalid language tag.")
            }
            key("validation.iam.lastNameRequired") {
                pl("Nazwisko jest wymagane.")
                en("Last name is required.")
            }
            key("iam.user.alreadyExists") {
                pl("Konto o tym adresie już istnieje.")
                en("An account with this address already exists.")
            }
            key("iam.identityProvider.failed") {
                pl("Nie udało się utworzyć konta.")
                en("The account could not be created.")
            }
            key("iam.role.user.description") {
                pl("Standardowy użytkownik aplikacji")
                en("Standard application user")
            }
            key("iam.role.admin.description") {
                pl("Administrator aplikacji")
                en("Application administrator")
            }
            key("iam.role.shipped.description") {
                pl("Rola dostarczona z platformą")
                en("Ships with the platform")
            }
        }
}
