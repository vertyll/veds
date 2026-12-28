package com.vertyll.veds.shared.web.openapi

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

/**
 * Externalized configuration for the generated OpenAPI document.
 *
 * Bound from `application.shared.openapi.*`. A service has to give its [apiId]; the rest has a default, and
 * [title] falls back to `spring.application.name`.
 *
 * Example:
 * ```yaml
 * application:
 *   shared:
 *     openapi:
 *       api-id: d0184f38-b98d-11e7-9c56-68f728c1ba70
 *       title: iam-service
 *       version: 1.4.0
 * ```
 */
@ConfigurationProperties(prefix = "application.shared.openapi")
@Validated
data class SharedOpenApiProperties(
    /** Tells the API from every other one: never changed, and never copied to another service. */
    @field:Pattern(regexp = API_ID)
    val apiId: String,
    /** Document title. Falls back to `spring.application.name` when unset. */
    val title: String? = null,
    /** Version reported in the document. */
    @field:NotBlank
    val version: String = DEFAULT_VERSION,
    /** Overrides the generated description when a service wants its own wording. */
    val description: String? = null,
) {
    private companion object {
        private const val API_ID: String = "[a-z0-9][a-z0-9-:.]{6,62}[a-z0-9]"
        private const val DEFAULT_VERSION: String = "2.0.0"
    }
}
