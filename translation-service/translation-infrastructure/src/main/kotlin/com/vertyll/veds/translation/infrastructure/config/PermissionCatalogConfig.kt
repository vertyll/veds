package com.vertyll.veds.translation.infrastructure.config

import com.vertyll.veds.sharedauthz.PermissionCatalog
import com.vertyll.veds.sharedauthz.RoleScope
import com.vertyll.veds.sharedauthz.permissions
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
internal class PermissionCatalogConfig {
    @Bean
    fun translationPermissionCatalog(): PermissionCatalog =
        permissions("translation") {
            permission(name = "TRANSLATIONS_VIEW", description = "View the translation catalog", scope = RoleScope.GLOBAL)
            permission(name = "TRANSLATIONS_EDIT", description = "Edit translations and import them in bulk", scope = RoleScope.GLOBAL)
        }
}
