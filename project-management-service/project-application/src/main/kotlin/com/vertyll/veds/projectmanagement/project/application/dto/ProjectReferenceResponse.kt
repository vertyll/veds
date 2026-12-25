package com.vertyll.veds.projectmanagement.project.application.dto

import java.util.UUID

/** A project another response points at; [name] is null where the project is gone. */
data class ProjectReferenceResponse(
    val id: UUID,
    val name: String?,
)
