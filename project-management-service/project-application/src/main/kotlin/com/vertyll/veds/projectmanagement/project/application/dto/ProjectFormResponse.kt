package com.vertyll.veds.projectmanagement.project.application.dto

/** What the settings of a project are filled from, in one answer: its labels with their texts in every language. */
data class ProjectFormResponse(
    val project: ProjectResponse,
    val categories: List<ProjectCategoryFormResponse>,
    val statuses: List<ProjectStatusFormResponse>,
)
