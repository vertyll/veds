package com.vertyll.veds.iam.infrastructure.config

import com.vertyll.veds.iam.application.command.RegisterPermissionCatalogCommand
import com.vertyll.veds.iam.application.port.inbound.command.PermissionCatalogUseCase
import com.vertyll.veds.iam.domain.model.RoleScope
import com.vertyll.veds.sharedauthz.PermissionCatalog
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

@Component
@Order(0)
internal class PermissionCatalogRegistrar(
    private val catalogs: List<PermissionCatalog>,
    private val permissionCatalog: PermissionCatalogUseCase,
) : ApplicationRunner {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        catalogs.forEach { catalog ->
            permissionCatalog.register(
                RegisterPermissionCatalogCommand(
                    module = catalog.module,
                    permissions =
                        catalog.definitions.map { definition ->
                            RegisterPermissionCatalogCommand.PermissionDeclaration(
                                name = definition.name,
                                description = definition.description,
                                scope = RoleScope.valueOf(definition.scope.name),
                            )
                        },
                    stockRoles =
                        catalog.stockRoles.map { role ->
                            RegisterPermissionCatalogCommand.StockRoleDeclaration(
                                name = role.name,
                                scope = RoleScope.valueOf(role.scope.name),
                                permissions = role.permissions,
                            )
                        },
                ),
            )
            logger.info("Registered {} permissions for module {}", catalog.definitions.size, catalog.module)
        }
    }
}
