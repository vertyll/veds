package com.vertyll.veds.projectmanagement.task.domain.model

import java.util.UUID

data class ProjectStatusRef(
    val statusId: UUID,
    val projectId: UUID,
    val names: Map<String, String>,
    val color: String,
    val completed: Boolean,
) {
    init {
        require(names.isNotEmpty()) { "a label projection must carry at least one name" }
    }

    fun resolve(language: LanguageTag): ResolvedLabel = names.resolveLabel(language)
}
