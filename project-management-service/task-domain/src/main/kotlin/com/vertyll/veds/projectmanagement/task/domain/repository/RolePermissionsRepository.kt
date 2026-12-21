package com.vertyll.veds.projectmanagement.task.domain.repository

import com.vertyll.veds.projectmanagement.task.domain.model.RolePermissionsRef

/** What a project role grants, read by the name a membership carries. */
fun interface RolePermissionsRepository {
    fun findByName(roleName: String): RolePermissionsRef?
}
