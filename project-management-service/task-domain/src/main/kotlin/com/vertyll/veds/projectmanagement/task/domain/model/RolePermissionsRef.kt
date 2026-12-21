package com.vertyll.veds.projectmanagement.task.domain.model

data class RolePermissionsRef(
    val roleName: String,
    val permissions: Set<String> = emptySet(),
    val unrestricted: Boolean = false,
) {
    fun grants(permission: TaskPermission): Boolean = unrestricted || permission.name in permissions
}
