package com.vertyll.veds.projectmanagement.project.domain.service

import com.vertyll.veds.projectmanagement.project.domain.error.ProjectError
import com.vertyll.veds.projectmanagement.project.domain.model.Project
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectMember
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectPermission
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectRole
import java.util.UUID

object ProjectAccessPolicy {
    private val RULES: List<AccessRule> =
        listOf(
            RESOURCE_STATE,
            OWNER_GRANT,
            PUBLIC_VISIBILITY,
            ROLE_GRANT,
        )

    fun evaluate(request: AccessRequest): AccessDecision =
        RULES.firstNotNullOfOrNull { it.evaluate(request) } ?: AccessDecision.Deny(ProjectError.PROJECT_ACCESS_DENIED)

    fun permits(
        project: Project,
        userId: UUID,
        member: ProjectMember?,
        role: ProjectRole?,
        permission: ProjectPermission,
    ): AccessDecision =
        evaluate(
            AccessRequest(
                subjectId = userId,
                action = permission,
                project = project,
                membership = member,
                role = role,
            ),
        )

    fun canView(
        project: Project,
        userId: UUID,
        member: ProjectMember?,
        role: ProjectRole?,
    ): Boolean = permits(project, userId, member, role, ProjectPermission.VIEW_PROJECT).isPermitted

    fun permissionsOf(
        project: Project,
        userId: UUID,
        member: ProjectMember?,
        role: ProjectRole?,
    ): Set<String> {
        val own = ProjectPermission.entries.filter { permits(project, userId, member, role, it).isPermitted }
        val mine = own.mapTo(mutableSetOf()) { it.name }
        if (role == null || !isGrantedByMembership(project, userId, member, role)) return mine

        return mine + role.permissions
    }

    private fun isGrantedByMembership(
        project: Project,
        userId: UUID,
        member: ProjectMember?,
        role: ProjectRole,
    ): Boolean = role.isActive && permits(project, userId, member, role, ProjectPermission.VIEW_PROJECT).isPermitted
}

private val RESOURCE_STATE =
    AccessRule { request ->
        if (!request.project.isActive && request.isMutating) {
            AccessDecision.Deny(ProjectError.PROJECT_ARCHIVED)
        } else {
            null
        }
    }

private val OWNER_GRANT =
    AccessRule { request -> if (request.isOwner) AccessDecision.Permit else null }

private val PUBLIC_VISIBILITY =
    AccessRule { request ->
        if (request.project.isPublic && request.action == ProjectPermission.VIEW_PROJECT) {
            AccessDecision.Permit
        } else {
            null
        }
    }

private val ROLE_GRANT =
    AccessRule { request ->
        when {
            !request.hasCoherentMembership -> AccessDecision.Deny(ProjectError.PROJECT_ACCESS_DENIED)
            request.role?.grants(request.action) == true -> AccessDecision.Permit
            else -> AccessDecision.Deny(ProjectError.PROJECT_ACCESS_DENIED)
        }
    }
