package com.vertyll.veds.projectmanagement.project.application.command

import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.project.domain.model.Translation

data class UpdateStatusCommand(
    val color: String,
    val stage: StatusStage,
    val translations: Set<Translation>,
    val isActive: Boolean,
)
