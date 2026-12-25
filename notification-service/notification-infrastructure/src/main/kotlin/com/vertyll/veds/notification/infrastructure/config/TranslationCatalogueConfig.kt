package com.vertyll.veds.notification.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TranslationCatalogueConfig {
    @Bean
    fun notificationTranslationCatalogue(): TranslationCatalogue =
        translations("notification-service") {
            key("notification.notFound") {
                pl("Nie znaleziono powiadomienia.")
                en("Notification not found.")
            }
            key("notification.projectInvitation") {
                pl("Zaproszenie do projektu {projectName}.")
                en("You have been invited to {projectName}.")
            }
            key("notification.projectMemberJoined") {
                pl("Dołączono Cię do projektu jako {roleCode}.")
                en("You joined the project as {roleCode}.")
            }
            key("notification.taskCreated") {
                pl("Nowe zadanie: {taskName}.")
                en("New task: {taskName}.")
            }
            key("notification.taskAssigned") {
                pl("Przypisano Ci zadanie.")
                en("A task was assigned to you.")
            }
            key("notification.taskStatusChanged") {
                pl("Zmieniono status zadania.")
                en("A task changed status.")
            }
            key("notification.taskCommentAdded") {
                pl("Nowy komentarz: {excerpt}")
                en("New comment: {excerpt}")
            }
            key("validation.notification.idsRequired") {
                pl("Nie wskazano powiadomień.")
                en("No notifications were given.")
            }
        }
}
