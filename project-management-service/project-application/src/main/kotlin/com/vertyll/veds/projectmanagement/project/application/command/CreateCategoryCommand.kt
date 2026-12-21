package com.vertyll.veds.projectmanagement.project.application.command

import com.vertyll.veds.projectmanagement.project.domain.model.Translation

data class CreateCategoryCommand(
    val color: String,
    val translations: Set<Translation>,
)
