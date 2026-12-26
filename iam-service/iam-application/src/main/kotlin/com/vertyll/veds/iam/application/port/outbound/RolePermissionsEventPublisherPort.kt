package com.vertyll.veds.iam.application.port.outbound

import com.vertyll.veds.iam.domain.model.Role

interface RolePermissionsEventPublisherPort {
    fun publishChanged(role: Role)

    fun publishRemoved(role: Role)
}
