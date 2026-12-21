package com.vertyll.veds.projectmanagement.task.infrastructure.project

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectRoleCode
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRoleRepository
import com.vertyll.veds.projectmanagement.task.domain.model.RolePermissionsRef
import com.vertyll.veds.projectmanagement.task.domain.repository.RolePermissionsRepository
import org.springframework.stereotype.Component

/**
 * Reads what a project role grants from the project module, which learns it from iam. An inactive
 * role, one iam no longer defines, grants nothing.
 */
@Component
internal class RolePermissionsAdapter(
    private val roles: ProjectRoleRepository,
) : RolePermissionsRepository {
    override fun findByName(roleName: String): RolePermissionsRef? =
        roles
            .findByCode(ProjectRoleCode(roleName))
            ?.takeIf { it.isActive }
            ?.let { RolePermissionsRef(roleName = it.code.value, permissions = it.permissions, unrestricted = it.unrestricted) }
}
