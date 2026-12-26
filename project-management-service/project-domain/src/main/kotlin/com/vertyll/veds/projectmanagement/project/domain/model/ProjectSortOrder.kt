package com.vertyll.veds.projectmanagement.project.domain.model

data class ProjectSortOrder(
    val field: ProjectSortField,
    val descending: Boolean = false,
)
