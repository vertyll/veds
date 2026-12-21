package com.vertyll.veds.projectmanagement.task.application

import com.vertyll.veds.projectmanagement.task.domain.model.ProjectCategoryRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectMembershipRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectStatusRef
import com.vertyll.veds.projectmanagement.task.domain.repository.ProjectDirectoryRepository
import java.util.UUID

internal class InMemoryProjectDirectory : ProjectDirectoryRepository {
    val projects = linkedMapOf<UUID, ProjectRef>()
    val categories = linkedMapOf<UUID, ProjectCategoryRef>()
    val statuses = linkedMapOf<UUID, ProjectStatusRef>()
    val memberships = mutableListOf<ProjectMembershipRef>()

    fun saveProject(project: ProjectRef) = project.also { projects[it.projectId] = it }

    override fun findProject(projectId: UUID) = projects[projectId]

    fun saveCategory(category: ProjectCategoryRef) = category.also { categories[it.categoryId] = it }

    fun removeCategory(categoryId: UUID) {
        categories.remove(categoryId)
    }

    override fun findCategories(projectId: UUID) = categories.values.filter { it.projectId == projectId }

    fun saveStatus(status: ProjectStatusRef) = status.also { statuses[it.statusId] = it }

    fun removeStatus(statusId: UUID) {
        statuses.remove(statusId)
    }

    override fun findStatuses(projectId: UUID) = statuses.values.filter { it.projectId == projectId }

    fun saveMembership(membership: ProjectMembershipRef) =
        membership.also { saved ->
            memberships.removeAll { existing -> existing.projectId == saved.projectId && existing.userId == saved.userId }
            memberships += saved
        }

    fun removeMembership(
        projectId: UUID,
        userId: UUID,
    ) {
        memberships.removeAll { it.projectId == projectId && it.userId == userId }
    }

    override fun findMembership(
        projectId: UUID,
        userId: UUID,
    ) = memberships.firstOrNull { it.projectId == projectId && it.userId == userId }

    override fun findMemberships(projectId: UUID) = memberships.filter { it.projectId == projectId }
}
