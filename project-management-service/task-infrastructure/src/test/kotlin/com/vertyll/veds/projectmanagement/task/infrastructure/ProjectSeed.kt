package com.vertyll.veds.projectmanagement.task.infrastructure

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.Project
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectCategory
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectMember
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectRole
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectRoleCode
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectStatus
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.project.domain.model.Translation
import com.vertyll.veds.projectmanagement.project.domain.model.UserRef
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectCategoryRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectMemberRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRoleRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectStatusRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.UserDirectoryRepository
import org.springframework.boot.test.context.TestComponent
import java.util.UUID

/**
 * Sets up the project data a task needs through the project module's own repositories, the data the
 * task module then reads through its ports.
 */
@TestComponent
internal class ProjectSeed(
    private val projects: ProjectRepository,
    private val roles: ProjectRoleRepository,
    private val members: ProjectMemberRepository,
    private val statuses: ProjectStatusRepository,
    private val categories: ProjectCategoryRepository,
    private val users: UserDirectoryRepository,
) {
    fun project(
        ownerId: UUID,
        name: String = "Apollo",
        hiddenWorkLogEnabled: Boolean = false,
        workLogDescriptionRequired: Boolean = false,
    ): UUID =
        projects
            .save(
                Project.create(
                    name = name,
                    description = null,
                    typeId = null,
                    ownerId = ownerId,
                    hiddenWorkLogEnabled = hiddenWorkLogEnabled,
                    workLogDescriptionRequired = workLogDescriptionRequired,
                ),
            ).id

    fun role(
        code: String,
        permissions: Set<String> = emptySet(),
        unrestricted: Boolean = false,
    ): UUID =
        roles.findByCode(ProjectRoleCode(code))?.id
            ?: roles
                .save(
                    ProjectRole.create(
                        code = ProjectRoleCode(code),
                        permissions = permissions,
                        translations = names(code),
                        unrestricted = unrestricted,
                    ),
                ).id

    fun member(
        projectId: UUID,
        userId: UUID,
        roleId: UUID,
    ) {
        members.save(ProjectMember.create(projectId = projectId, userId = userId, roleId = roleId))
    }

    fun status(
        projectId: UUID,
        name: String,
        color: String = "#00ff00",
        stage: StatusStage = StatusStage.IN_PROGRESS,
        position: Int = 0,
    ): UUID =
        statuses
            .save(
                ProjectStatus.create(
                    projectId = projectId,
                    color = color,
                    stage = stage,
                    position = position,
                    translations = names(name),
                ),
            ).id

    fun category(
        projectId: UUID,
        name: String,
        color: String = "#ff0000",
    ): UUID = categories.save(ProjectCategory.create(projectId = projectId, color = color, translations = names(name))).id

    fun user(
        userId: UUID,
        email: String,
        firstName: String? = null,
        lastName: String? = null,
    ) {
        users.save(UserRef(userId = userId, email = email, firstName = firstName, lastName = lastName))
    }

    private fun names(name: String) = setOf(Translation(language = LanguageTag("en"), name = name))
}
