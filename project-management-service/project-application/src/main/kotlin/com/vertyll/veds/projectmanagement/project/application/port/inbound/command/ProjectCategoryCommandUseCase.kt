package com.vertyll.veds.projectmanagement.project.application.port.inbound.command

import com.vertyll.veds.projectmanagement.project.application.command.CreateCategoryCommand
import com.vertyll.veds.projectmanagement.project.application.command.UpdateCategoryCommand
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectCategoryFormResponse
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import java.util.UUID

interface ProjectCategoryCommandUseCase {
    fun createCategory(
        projectId: UUID,
        command: CreateCategoryCommand,
        actorId: UUID,
        language: LanguageTag,
    ): ProjectCategoryFormResponse

    fun updateCategory(
        projectId: UUID,
        categoryId: UUID,
        command: UpdateCategoryCommand,
        actorId: UUID,
        language: LanguageTag,
        version: Long? = null,
    ): ProjectCategoryFormResponse

    fun deleteCategory(
        projectId: UUID,
        categoryId: UUID,
        actorId: UUID,
    )
}
