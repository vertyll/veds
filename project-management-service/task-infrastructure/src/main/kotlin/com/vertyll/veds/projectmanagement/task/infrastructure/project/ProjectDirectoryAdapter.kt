package com.vertyll.veds.projectmanagement.task.infrastructure.project

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectCategory
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectStatus
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.project.domain.model.names
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectCategoryRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectMemberRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRoleRepository
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectStatusRepository
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectCategoryRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectMembershipRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectStatusRef
import com.vertyll.veds.projectmanagement.task.domain.repository.ProjectDirectoryRepository
import org.springframework.stereotype.Component
import java.util.UUID

/**
 * Answers the task module's questions about a project from the project module, in the same
 * transaction: what the task module reads is what the project module holds, with no copy to lag
 * behind it.
 */
@Component
internal class ProjectDirectoryAdapter(
    private val projects: ProjectRepository,
    private val categories: ProjectCategoryRepository,
    private val statuses: ProjectStatusRepository,
    private val members: ProjectMemberRepository,
    private val roles: ProjectRoleRepository,
) : ProjectDirectoryRepository {
    override fun findProject(projectId: UUID): ProjectRef? =
        projects.findById(projectId)?.let { project ->
            ProjectRef(
                projectId = project.id,
                name = project.name,
                isActive = project.isActive,
                hiddenWorkLogEnabled = project.hiddenWorkLogEnabled,
                workLogDescriptionRequired = project.workLogDescriptionRequired,
            )
        }

    override fun findCategories(projectId: UUID): List<ProjectCategoryRef> = categories.findAllByProjectId(projectId).map { it.toRef() }

    override fun findStatuses(projectId: UUID): List<ProjectStatusRef> = statuses.findAllByProjectId(projectId).map { it.toRef() }

    override fun findMembership(
        projectId: UUID,
        userId: UUID,
    ): ProjectMembershipRef? =
        members.findByProjectIdAndUserId(projectId, userId)?.let { member ->
            ProjectMembershipRef(
                projectId = member.projectId,
                userId = member.userId,
                roleCode = (roles.findById(member.roleId) ?: missingRole(member.roleId)).code.value,
            )
        }

    override fun findMemberships(projectId: UUID): List<ProjectMembershipRef> {
        val members = members.findAllByProjectId(projectId)
        if (members.isEmpty()) return emptyList()
        val rolesById = roles.findAll().associateBy { it.id }
        return members.map { member ->
            ProjectMembershipRef(
                projectId = member.projectId,
                userId = member.userId,
                roleCode = (rolesById[member.roleId] ?: missingRole(member.roleId)).code.value,
            )
        }
    }

    private fun missingRole(roleId: UUID): Nothing = error("membership refers to project role $roleId, which does not exist")

    private fun ProjectCategory.toRef() =
        ProjectCategoryRef(categoryId = id, projectId = projectId, names = translations.names(), color = color)

    private fun ProjectStatus.toRef() =
        ProjectStatusRef(
            statusId = id,
            projectId = projectId,
            names = translations.names(),
            color = color,
            completed = stage == StatusStage.DONE,
        )
}
