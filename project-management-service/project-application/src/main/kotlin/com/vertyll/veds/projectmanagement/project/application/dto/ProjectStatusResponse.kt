package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import java.util.UUID

data class ProjectStatusResponse(
    val id: UUID,
    val project: ObjectReference,
    val name: String,
    val language: String,
    val color: String,
    val stage: StatusStage,
    val position: Int,
    val isActive: Boolean,
    val version: Long?,
)
