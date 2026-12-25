package com.vertyll.veds.projectmanagement.project.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun projectTranslationCatalogue(): TranslationCatalogue =
        translations("project-management-service") {
            key("project.notFound") {
                pl("Nie znaleziono projektu.")
                en("Project not found.")
            }
            key("project.accessDenied") {
                pl("Nie masz uprawnień do tej operacji.")
                en("You do not have permission to do this.")
            }
            key("project.archived") {
                pl("Projekt jest zarchiwizowany i nie można go zmieniać.")
                en("This project is archived and cannot be changed.")
            }
            key("project.type.notFound") {
                pl("Nie znaleziono typu projektu.")
                en("Project type not found.")
            }
            key("project.role.notFound") {
                pl("Nie znaleziono roli projektowej.")
                en("Project role not found.")
            }
            key("project.role.notConfigured") {
                pl("Role projektowe nie są skonfigurowane.")
                en("Project roles are not configured.")
            }
            key("project.category.notFound") {
                pl("Nie znaleziono kategorii.")
                en("Category not found.")
            }
            key("project.status.orderIncomplete") {
                pl("Kolejność musi wymieniać każdy status projektu dokładnie raz.")
                en("The order must name each status of the project exactly once.")
            }
            key("validation.project.statusStageRequired") {
                pl("Etap statusu jest wymagany.")
                en("The stage of the status is required.")
            }
            key("validation.project.statusOrderRequired") {
                pl("Kolejność statusów jest wymagana.")
                en("The order of the statuses is required.")
            }
            key("project.status.notFound") {
                pl("Nie znaleziono statusu.")
                en("Status not found.")
            }
            key("project.member.notFound") {
                pl("Nie znaleziono członka projektu.")
                en("Project member not found.")
            }
            key("project.member.alreadyJoined") {
                pl("Ta osoba jest już w projekcie.")
                en("This person is already a member.")
            }
            key("project.member.ownerImmutable") {
                pl("Nie można zmienić roli właściciela projektu.")
                en("The project owner's role cannot be changed.")
            }
            key("project.invitation.notFound") {
                pl("Nie znaleziono zaproszenia.")
                en("Invitation not found.")
            }
            key("project.invitation.notPending") {
                pl("To zaproszenie zostało już rozpatrzone.")
                en("This invitation has already been answered.")
            }
            key("project.invitation.expired") {
                pl("Zaproszenie wygasło.")
                en("The invitation has expired.")
            }
            key("project.invitation.alreadySent") {
                pl("Ta osoba ma już oczekujące zaproszenie.")
                en("This person already has a pending invitation.")
            }
            key("project.invitation.notAddressedToCaller") {
                pl("To zaproszenie nie jest skierowane do Ciebie.")
                en("This invitation was not addressed to you.")
            }
            key("project.translation.missing") {
                pl("Brakuje tłumaczeń dla: {missing}.")
                en("Translations are missing for: {missing}.")
            }
            key("validation.project.nameRequired") {
                pl("Nazwa projektu jest wymagana.")
                en("Project name is required.")
            }
            key("validation.project.nameTooLong") {
                pl("Nazwa projektu jest za długa.")
                en("Project name is too long.")
            }
            key("validation.project.descriptionTooLong") {
                pl("Opis jest za długi.")
                en("Description is too long.")
            }
            key("validation.project.colorRequired") {
                pl("Kolor jest wymagany.")
                en("Colour is required.")
            }
            key("validation.project.translationsRequired") {
                pl("Wymagane jest co najmniej jedno tłumaczenie.")
                en("At least one translation is required.")
            }
            key("validation.project.translationNameRequired") {
                pl("Nazwa tłumaczenia jest wymagana.")
                en("Translation name is required.")
            }
            key("validation.project.inviteeEmailRequired") {
                pl("Adres e-mail jest wymagany.")
                en("E-mail address is required.")
            }
            key("validation.project.inviteeEmailInvalid") {
                pl("Nieprawidłowy adres e-mail.")
                en("Invalid e-mail address.")
            }
        }
}
