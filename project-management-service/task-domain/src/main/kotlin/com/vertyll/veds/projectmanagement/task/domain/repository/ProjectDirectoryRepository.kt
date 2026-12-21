package com.vertyll.veds.projectmanagement.task.domain.repository

import com.vertyll.veds.projectmanagement.task.domain.model.ProjectCategoryRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectMembershipRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectRef
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectStatusRef
import java.util.UUID

/**
 * What the task module reads of the project a task belongs to: the project itself, its categories,
 * statuses and memberships. The project module owns them; this port is the task module's own view of
 * them, so its core never depends on the project module's.
 */
interface ProjectDirectoryRepository {
    fun findProject(projectId: UUID): ProjectRef?

    fun findCategories(projectId: UUID): List<ProjectCategoryRef>

    fun findStatuses(projectId: UUID): List<ProjectStatusRef>

    fun findMembership(
        projectId: UUID,
        userId: UUID,
    ): ProjectMembershipRef?

    fun findMemberships(projectId: UUID): List<ProjectMembershipRef>
}
