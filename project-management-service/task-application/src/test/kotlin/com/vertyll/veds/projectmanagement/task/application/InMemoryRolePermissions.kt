package com.vertyll.veds.projectmanagement.task.application

import com.vertyll.veds.projectmanagement.task.domain.model.RolePermissionsRef
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.repository.RolePermissionsRepository

internal class InMemoryRolePermissions : RolePermissionsRepository {
    private val stored = linkedMapOf<String, RolePermissionsRef>()

    init {
        stockRole("MANAGER", TaskPermission.entries.toSet())
        stockRole(
            "MEMBER",
            setOf(
                TaskPermission.VIEW_TASKS,
                TaskPermission.MANAGE_TASKS,
                TaskPermission.COMMENT,
                TaskPermission.LOG_WORK,
                TaskPermission.VIEW_TEAM_COMMENTS,
            ),
        )
        stockRole("CLIENT", setOf(TaskPermission.VIEW_TASKS, TaskPermission.COMMENT))
    }

    fun stockRole(
        name: String,
        granted: Set<TaskPermission>,
    ) = save(RolePermissionsRef(roleName = name, permissions = granted.mapTo(mutableSetOf()) { it.name }))

    fun save(role: RolePermissionsRef) = role.also { stored[it.roleName] = it }

    override fun findByName(roleName: String) = stored[roleName]
}
