package com.vertyll.veds.iam.application

import com.vertyll.veds.iam.application.port.outbound.RolePermissionsEventPublisherPort
import com.vertyll.veds.iam.domain.model.Role

internal class RecordingRolePermissionsPublisher : RolePermissionsEventPublisherPort {
    val changed = mutableListOf<Role>()
    val removed = mutableListOf<String>()

    override fun publishChanged(role: Role) {
        changed += role
    }

    override fun publishRemoved(role: Role) {
        removed += role.name
    }
}
