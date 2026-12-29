package com.vertyll.veds.shared.web.openapi

import com.vertyll.veds.sharedpaging.PageCursor
import io.swagger.v3.core.converter.ModelConverter
import io.swagger.v3.core.jackson.ModelResolver
import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Contact
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springdoc.core.customizers.OperationCustomizer
import org.springdoc.core.utils.SpringDocUtils
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.json.JsonMapper

/**
 * Gives every service's generated OpenAPI document a name and a bearer-token scheme.
 *
 * Left to its defaults springdoc emits `OpenAPI definition` / `v0` and no security scheme, so
 * every service would publish a document indistinguishable from the next and Swagger UI would
 * offer no Authorize button — which matters because almost every endpoint requires a JWT.
 *
 * Registered here rather than per service so the description stays identical everywhere; a
 * service that wants its own document simply declares its own [OpenAPI] bean.
 */
@Configuration
@ConditionalOnClass(OpenAPI::class)
@ConditionalOnBooleanProperty("springdoc.api-docs.enabled")
@EnableConfigurationProperties(SharedOpenApiProperties::class)
internal class SharedOpenApiAutoConfiguration {
    init {
        // A cursor is written as an address and read from a text.
        SpringDocUtils
            .getConfig()
            .replaceWithClass(PageCursor::class.java, String::class.java)
            .addSimpleTypesForParameterObject(PageCursor::class.java)
    }

    /**
     * `spring.application.name` reaches Kotlin as a platform type, so the analyzer reads the
     * second elvis as dead. It is not: a service that sets no name gets [FALLBACK_NAME].
     */
    @Suppress("kotlin:S6619")
    @Bean
    @ConditionalOnMissingBean
    fun sharedOpenApi(
        properties: SharedOpenApiProperties,
        environment: Environment,
    ): OpenAPI {
        val name = properties.title ?: environment.getProperty("spring.application.name") ?: FALLBACK_NAME
        return OpenAPI()
            .info(
                Info()
                    .title(name)
                    .version(properties.version)
                    .contact(Contact().name("Vertyll").url("https://github.com/vertyll/veds"))
                    .extensions(mapOf("x-api-id" to properties.apiId, "x-audience" to ONLY_THIS_PRODUCT))
                    .description(
                        properties.description
                            ?: "REST API of $name. Endpoints require a Keycloak-issued bearer token unless stated otherwise.",
                    ),
            ).components(
                Components().addSecuritySchemes(
                    OperationDescriptions.BEARER,
                    SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT"),
                ),
            )
    }

    /** Names the fields in the description as the API writes them; springdoc reads the models with a mapper of its own. */
    @Bean
    @ConditionalOnClass(ModelResolver::class)
    @ConditionalOnMissingBean
    fun modelResolver(): ModelResolver =
        ModelResolver(
            JsonMapper
                .builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build(),
        ).openapi31(true)

    /** Says of every endpoint which permission it asks for and how it refuses. */
    @Bean
    @ConditionalOnClass(OperationCustomizer::class)
    fun operationDescriptions() = OperationDescriptions()

    /** Describes as open the enumerations that the modules of the service declare so. */
    @Bean
    @ConditionalOnClass(ModelConverter::class)
    @ConditionalOnBean(OpenEnumerations::class)
    fun openEnumerationConverter(declared: List<OpenEnumerations>): ModelConverter = OpenEnumerationConverter(declared)

    private companion object {
        private const val ONLY_THIS_PRODUCT = "component-internal"
        private const val FALLBACK_NAME = "veds-service"
    }
}
