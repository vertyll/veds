package com.vertyll.veds.projectmanagement.task.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class TaskTranslationCatalogueConfig {
    @Bean
    fun taskTranslationCatalogue(): TranslationCatalogue =
        translations("project-management-service") {
            key("task.notFound") {
                pl("Nie znaleziono zadania.")
                en("Task not found.")
            }
            key("task.accessDenied") {
                pl("Nie masz uprawnień do tego zadania.")
                en("You do not have permission for this task.")
            }
            key("task.comment.notFound") {
                pl("Nie znaleziono komentarza.")
                en("Comment not found.")
            }
            key("task.comment.notAuthoredByCaller") {
                pl("Możesz edytować tylko własne komentarze.")
                en("You can only edit your own comments.")
            }
            key("task.workLog.invalidVisibility") {
                pl("Nieznany zakres widoczności dziennika pracy.")
                en("Unknown work log visibility.")
            }
            key("task.workLog.notFound") {
                pl("Nie znaleziono wpisu czasu pracy.")
                en("Work log entry not found.")
            }
            key("task.workLog.notAuthoredByCaller") {
                pl("Możesz edytować tylko własne wpisy czasu pracy.")
                en("You can only edit your own work log entries.")
            }
            key("task.project.notKnown") {
                pl("Projekt nie jest jeszcze znany tej usłudze.")
                en("This service does not know that project yet.")
            }
            key("task.project.archived") {
                pl("Projekt jest zarchiwizowany.")
                en("The project is archived.")
            }
            key("task.status.notInProject") {
                pl("Ten status nie należy do projektu.")
                en("That status does not belong to the project.")
            }
            key("task.category.notInProject") {
                pl("Ta kategoria nie należy do projektu.")
                en("That category does not belong to the project.")
            }
            key("task.epic.notInProject") {
                pl("Ten epik nie należy do projektu.")
                en("That epic does not belong to the project.")
            }
            key("task.epic.standsAlone") {
                pl("Epik nie może należeć do innego epiku ani do sprintu.")
                en("An epic cannot belong to another epic or to a sprint.")
            }
            key("task.workLog.descriptionRequired") {
                pl("W tym projekcie wpis czasu musi mieć opis.")
                en("In this project a time entry must have a description.")
            }
            key("task.sprint.notFound") {
                pl("Nie znaleziono sprintu.")
                en("Sprint not found.")
            }
            key("task.sprint.notInProject") {
                pl("Ten sprint nie należy do projektu.")
                en("That sprint does not belong to the project.")
            }
            key("task.sprint.datesOutOfOrder") {
                pl("Sprint nie może kończyć się przed rozpoczęciem.")
                en("A sprint cannot end before it starts.")
            }
            key("task.sprint.closed") {
                pl("Ten sprint jest już zakończony.")
                en("That sprint is already completed.")
            }
            key("task.sprint.notPlanned") {
                pl("Ten sprint już się rozpoczął.")
                en("That sprint has already started.")
            }
            key("task.sprint.notActive") {
                pl("Zakończyć można tylko trwający sprint.")
                en("Only a running sprint can be completed.")
            }
            key("task.sprint.alreadyActive") {
                pl("W projekcie trwa już inny sprint. Najpierw go zakończ.")
                en("Another sprint is running in the project. Complete it first.")
            }
            key("task.link.notFound") {
                pl("Nie znaleziono powiązania.")
                en("Link not found.")
            }
            key("task.link.notAllowed") {
                pl("Powiązać można dwa różne zadania tego samego projektu.")
                en("Only two different tasks of one project can be linked.")
            }
            key("task.link.exists") {
                pl("Te zadania są już tak powiązane.")
                en("Those tasks are already linked that way.")
            }
            key("validation.task.pointsNegative") {
                pl("Punkty nie mogą być ujemne.")
                en("Story points cannot be negative.")
            }
            key("validation.task.estimateNegative") {
                pl("Szacowany czas nie może być ujemny.")
                en("The estimated time cannot be negative.")
            }
            key("validation.task.durationInMinutes") {
                pl("Czas podaje się w pełnych minutach.")
                en("Time is given in whole minutes.")
            }
            key("validation.task.sprint.nameRequired") {
                pl("Nazwa sprintu jest wymagana.")
                en("The name of the sprint is required.")
            }
            key("validation.task.sprint.nameTooLong") {
                pl("Nazwa sprintu może mieć najwyżej 255 znaków.")
                en("The name of a sprint may be at most 255 characters.")
            }
            key("validation.task.sprint.datesRequired") {
                pl("Daty rozpoczęcia i zakończenia są wymagane.")
                en("The start and end dates are required.")
            }
            key("validation.task.sprint.datesInOrder") {
                pl("Sprint nie może kończyć się przed rozpoczęciem.")
                en("A sprint cannot end before it starts.")
            }
            key("validation.task.link.targetRequired") {
                pl("Wybierz zadanie do powiązania.")
                en("Choose the task to link.")
            }
            key("validation.task.link.typeRequired") {
                pl("Rodzaj powiązania jest wymagany.")
                en("The kind of the link is required.")
            }
            key("task.assignee.notAMember") {
                pl("Ta osoba nie jest członkiem projektu.")
                en("That person is not a member of the project.")
            }
            key("validation.task.nameRequired") {
                pl("Nazwa zadania jest wymagana.")
                en("The name of the task is required.")
            }
            key("validation.task.nameTooLong") {
                pl("Nazwa zadania może mieć najwyżej 255 znaków.")
                en("The name of a task may be at most 255 characters.")
            }
            key("validation.task.workLog.durationPositive") {
                pl("Zalogowany czas musi być większy od zera.")
                en("Logged time must be greater than zero.")
            }
            key("validation.task.workLog.durationTooLarge") {
                pl("Pojedynczy wpis nie może przekraczać 24 godzin.")
                en("A single entry cannot exceed 24 hours.")
            }
            key("validation.task.workLog.workDateRequired") {
                pl("Data wykonania pracy jest wymagana.")
                en("The date the work was done is required.")
            }
            key("validation.task.workLog.descriptionTooLong") {
                pl("Opis wpisu może mieć najwyżej 500 znaków.")
                en("An entry description may be at most 500 characters.")
            }
            key("validation.task.batchEmpty") {
                pl("Nie wybrano żadnego zadania.")
                en("No tasks were selected.")
            }
            key("validation.task.commentContentRequired") {
                pl("Treść komentarza jest wymagana.")
                en("Comment content is required.")
            }
        }
}
