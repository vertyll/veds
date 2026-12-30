package com.vertyll.veds.iam.application.port.inbound.command

import com.vertyll.veds.iam.application.command.RegisterPermissionCatalogCommand

@Suppress("kotlin:S6517")
interface PermissionCatalogUseCase {
    fun register(command: RegisterPermissionCatalogCommand)
}
