package com.vertyll.veds.projectmanagement.project.application.command

import com.vertyll.veds.projectmanagement.project.domain.model.EstimationUnit
import java.util.UUID

data class CreateProjectCommand(
    val name: String,
    val description: String?,
    val typeId: UUID?,
    val iconFileId: UUID?,
    val hiddenWorkLogEnabled: Boolean = false,
    val workLogDescriptionRequired: Boolean = false,
    val estimationUnit: EstimationUnit = EstimationUnit.STORY_POINTS,
)
