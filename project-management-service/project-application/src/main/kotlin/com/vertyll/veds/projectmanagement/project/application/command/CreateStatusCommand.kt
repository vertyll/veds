package com.vertyll.veds.projectmanagement.project.application.command

import com.vertyll.veds.projectmanagement.project.domain.model.Translation

data class CreateStatusCommand(
    val color: String,
    val translations: Set<Translation>,
)
