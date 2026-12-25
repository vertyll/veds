package com.vertyll.veds.projectmanagement.project.application.dto

import java.util.UUID

data class ProjectCategoryResponse(
    val id: UUID,
    val project: ObjectReference,
    val name: String,
    val language: String,
    val color: String,
    val isActive: Boolean,
    val version: Long?,
)
