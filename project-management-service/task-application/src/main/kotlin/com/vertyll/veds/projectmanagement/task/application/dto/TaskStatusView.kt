package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectStatusRef
import java.util.UUID

/** The status of a task, with its name and the [language] that name is in. */
data class TaskStatusView(
    val id: UUID,
    val name: String,
    val language: String,
    val color: String,
) {
    companion object {
        fun from(
            status: ProjectStatusRef,
            language: LanguageTag,
        ): TaskStatusView {
            val label = status.resolve(language)
            return TaskStatusView(id = status.statusId, name = label.name, language = label.language, color = status.color)
        }
    }
}
