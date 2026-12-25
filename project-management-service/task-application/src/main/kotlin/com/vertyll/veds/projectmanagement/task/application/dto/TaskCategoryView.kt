package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectCategoryRef
import java.util.UUID

/** A category of a task, with its name and the [language] that name is in. */
data class TaskCategoryView(
    val id: UUID,
    val name: String,
    val language: String,
    val color: String,
) {
    companion object {
        fun from(
            category: ProjectCategoryRef,
            language: LanguageTag,
        ): TaskCategoryView {
            val label = category.resolve(language)
            return TaskCategoryView(id = category.categoryId, name = label.name, language = label.language, color = category.color)
        }
    }
}
