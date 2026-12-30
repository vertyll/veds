package com.vertyll.veds.shared.translation.client

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.sharedtranslation.TranslationCatalogRegistrar
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

/**
 * Publishes a catalog to `translation-service` over HTTP.
 *
 * HTTP rather than an event, because the caller wants an answer: a key rejected
 * for belonging to another service is a deployment mistake worth seeing in the
 * logs of the service that made it, not a message failing silently in a consumer
 * somewhere else.
 *
 * The client is built from Boot's [RestClient.Builder], so the connect and read timeouts set under
 * `spring.http.clients` bound every call.
 */
@Component
class TranslationCatalogRegistrarAdapter(
    properties: TranslationClientProperties,
    restClientBuilder: RestClient.Builder,
) : TranslationCatalogRegistrar {
    private val client: RestClient = restClientBuilder.baseUrl(properties.baseUrl).build()

    override fun register(catalog: TranslationCatalog) {
        client
            .post()
            .uri("/internal/translations/catalog")
            .contentType(MediaType.APPLICATION_JSON)
            .body(
                RegisterCatalogPayload(
                    sourceService = catalog.sourceService,
                    entries =
                        catalog.definitions.map { definition ->
                            CatalogEntryPayload(
                                key = definition.key,
                                description = definition.description,
                                defaultValues = definition.defaultValues,
                                locked = definition.locked,
                            )
                        },
                ),
            ).retrieve()
            .toBodilessEntity()
    }

    internal data class RegisterCatalogPayload(
        val sourceService: String,
        val entries: List<CatalogEntryPayload>,
    )

    internal data class CatalogEntryPayload(
        val key: String,
        val description: String?,
        val defaultValues: Map<String, String>,
        val locked: Boolean,
    )
}
