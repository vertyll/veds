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
            key("task.not_found") {
                pl("Nie znaleziono zadania.")
                en("Task not found.")
            }
            key("task.access_denied") {
                pl("Nie masz uprawnień do tego zadania.")
                en("You do not have permission for this task.")
            }
            key("task.comment.not_found") {
                pl("Nie znaleziono komentarza.")
                en("Comment not found.")
            }
            key("task.comment.not_authored_by_caller") {
                pl("Możesz edytować tylko własne komentarze.")
                en("You can only edit your own comments.")
            }
            key("task.work_log.invalid_visibility") {
                pl("Nieznany zakres widoczności dziennika pracy.")
                en("Unknown work log visibility.")
            }
            key("task.work_log.not_found") {
                pl("Nie znaleziono wpisu czasu pracy.")
                en("Work log entry not found.")
            }
            key("task.work_log.not_authored_by_caller") {
                pl("Możesz edytować tylko własne wpisy czasu pracy.")
                en("You can only edit your own work log entries.")
            }
            key("task.project.not_known") {
                pl("Projekt nie jest jeszcze znany tej usłudze.")
                en("This service does not know that project yet.")
            }
            key("task.project.archived") {
                pl("Projekt jest zarchiwizowany.")
                en("The project is archived.")
            }
            key("task.status.not_in_project") {
                pl("Ten status nie należy do projektu.")
                en("That status does not belong to the project.")
            }
            key("task.category.not_in_project") {
                pl("Ta kategoria nie należy do projektu.")
                en("That category does not belong to the project.")
            }
            key("task.epic.not_in_project") {
                pl("Ten epik nie należy do projektu.")
                en("That epic does not belong to the project.")
            }
            key("task.epic.stands_alone") {
                pl("Epik nie może należeć do innego epiku ani do sprintu.")
                en("An epic cannot belong to another epic or to a sprint.")
            }
            key("task.work_log.description_required") {
                pl("W tym projekcie wpis czasu musi mieć opis.")
                en("In this project a time entry must have a description.")
            }
            key("task.sprint.not_found") {
                pl("Nie znaleziono sprintu.")
                en("Sprint not found.")
            }
            key("task.sprint.not_in_project") {
                pl("Ten sprint nie należy do projektu.")
                en("That sprint does not belong to the project.")
            }
            key("task.sprint.dates_out_of_order") {
                pl("Sprint nie może kończyć się przed rozpoczęciem.")
                en("A sprint cannot end before it starts.")
            }
            key("task.sprint.closed") {
                pl("Ten sprint jest już zakończony.")
                en("That sprint is already completed.")
            }
            key("task.sprint.not_planned") {
                pl("Ten sprint już się rozpoczął.")
                en("That sprint has already started.")
            }
            key("task.sprint.not_active") {
                pl("Zakończyć można tylko trwający sprint.")
                en("Only a running sprint can be completed.")
            }
            key("task.sprint.already_active") {
                pl("W projekcie trwa już inny sprint. Najpierw go zakończ.")
                en("Another sprint is running in the project. Complete it first.")
            }
            key("task.link.not_found") {
                pl("Nie znaleziono powiązania.")
                en("Link not found.")
            }
            key("task.link.not_allowed") {
                pl("Powiązać można dwa różne zadania tego samego projektu.")
                en("Only two different tasks of one project can be linked.")
            }
            key("task.link.exists") {
                pl("Te zadania są już tak powiązane.")
                en("Those tasks are already linked that way.")
            }
            key("validation.task.points_negative") {
                pl("Punkty nie mogą być ujemne.")
                en("Story points cannot be negative.")
            }
            key("validation.task.estimate_negative") {
                pl("Szacowany czas nie może być ujemny.")
                en("The estimated time cannot be negative.")
            }
            key("validation.task.sprint.name_required") {
                pl("Nazwa sprintu jest wymagana.")
                en("The name of the sprint is required.")
            }
            key("validation.task.sprint.name_too_long") {
                pl("Nazwa sprintu może mieć najwyżej 255 znaków.")
                en("The name of a sprint may be at most 255 characters.")
            }
            key("validation.task.sprint.dates_required") {
                pl("Daty rozpoczęcia i zakończenia są wymagane.")
                en("The start and end dates are required.")
            }
            key("validation.task.sprint.dates_in_order") {
                pl("Sprint nie może kończyć się przed rozpoczęciem.")
                en("A sprint cannot end before it starts.")
            }
            key("validation.task.link.target_required") {
                pl("Wybierz zadanie do powiązania.")
                en("Choose the task to link.")
            }
            key("validation.task.link.type_required") {
                pl("Rodzaj powiązania jest wymagany.")
                en("The kind of the link is required.")
            }
            key("task.assignee.not_a_member") {
                pl("Ta osoba nie jest członkiem projektu.")
                en("That person is not a member of the project.")
            }
            key("validation.task.name_required") {
                pl("Nazwa zadania jest wymagana.")
                en("The name of the task is required.")
            }
            key("validation.task.name_too_long") {
                pl("Nazwa zadania może mieć najwyżej 255 znaków.")
                en("The name of a task may be at most 255 characters.")
            }
            key("validation.task.work_log.minutes_positive") {
                pl("Zalogowany czas musi być większy od zera.")
                en("Logged time must be greater than zero.")
            }
            key("validation.task.work_log.minutes_too_large") {
                pl("Pojedynczy wpis nie może przekraczać 24 godzin.")
                en("A single entry cannot exceed 24 hours.")
            }
            key("validation.task.work_log.worked_on_required") {
                pl("Data wykonania pracy jest wymagana.")
                en("The date the work was done is required.")
            }
            key("validation.task.work_log.description_too_long") {
                pl("Opis wpisu może mieć najwyżej 500 znaków.")
                en("An entry description may be at most 500 characters.")
            }
            key("validation.task.batch_empty") {
                pl("Nie wybrano żadnego zadania.")
                en("No tasks were selected.")
            }
            key("validation.task.comment_content_required") {
                pl("Treść komentarza jest wymagana.")
                en("Comment content is required.")
            }
        }
}
