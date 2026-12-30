package com.vertyll.veds.shared.authz.client

import com.vertyll.veds.sharedauthz.PermissionCatalog
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

/**
 * Publishes a module's permission catalog to `iam-service` over HTTP.
 *
 * HTTP rather than an event, for the same reason the translation catalog uses
 * it: a rejected catalog is a deployment mistake, and it belongs in the log of
 * the service that made it rather than failing quietly in a consumer elsewhere.
 *
 * The client is built from Boot's [RestClient.Builder], so the connect and read timeouts set under
 * `spring.http.clients` bound every call.
 */
@Component
class PermissionCatalogRegistrarAdapter(
    properties: AuthzClientProperties,
    restClientBuilder: RestClient.Builder,
) {
    private val client: RestClient = restClientBuilder.baseUrl(properties.baseUrl).build()

    /** Sends [catalog] to iam-service. */
    fun register(catalog: PermissionCatalog) {
        client
            .post()
            .uri("/internal/authz/catalog")
            .contentType(MediaType.APPLICATION_JSON)
            .body(
                RegisterCatalogPayload(
                    module = catalog.module,
                    permissions =
                        catalog.definitions.map {
                            PermissionPayload(name = it.name, description = it.description, scope = it.scope.name)
                        },
                    stockRoles =
                        catalog.stockRoles.map {
                            StockRolePayload(name = it.name, scope = it.scope.name, permissions = it.permissions)
                        },
                ),
            ).retrieve()
            .toBodilessEntity()
    }

    internal data class RegisterCatalogPayload(
        val module: String,
        val permissions: List<PermissionPayload>,
        val stockRoles: List<StockRolePayload>,
    )

    internal data class StockRolePayload(
        val name: String,
        val scope: String,
        val permissions: Set<String>,
    )

    internal data class PermissionPayload(
        val name: String,
        val description: String?,
        val scope: String,
    )
}
