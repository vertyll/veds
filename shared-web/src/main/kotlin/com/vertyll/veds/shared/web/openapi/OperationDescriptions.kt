package com.vertyll.veds.shared.web.openapi

import com.vertyll.veds.shared.web.paging.TotalCount
import com.vertyll.veds.shared.web.security.PublicEndpoint
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.Operation
import io.swagger.v3.oas.models.headers.Header
import io.swagger.v3.oas.models.media.Content
import io.swagger.v3.oas.models.media.IntegerSchema
import io.swagger.v3.oas.models.media.MediaType
import io.swagger.v3.oas.models.media.ObjectSchema
import io.swagger.v3.oas.models.media.Schema
import io.swagger.v3.oas.models.media.StringSchema
import io.swagger.v3.oas.models.responses.ApiResponse
import io.swagger.v3.oas.models.responses.ApiResponses
import io.swagger.v3.oas.models.security.SecurityRequirement
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springdoc.core.customizers.OperationCustomizer
import org.springframework.core.annotation.AnnotatedElementUtils
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.method.HandlerMethod

/**
 * Says of every endpoint what its annotations already tell: which permission it asks for, and that it
 * refuses with a problem document. A refusal anyone expects, such as `401` or `404`, is the `default`
 * response; one of the endpoint's own is an `@ApiResponse` on its function. An endpoint that names no
 * permission asks for `uid`, which is how the Zalando guidelines say that anyone signed in may call it.
 */
internal class OperationDescriptions :
    OperationCustomizer,
    OpenApiCustomizer {
    override fun customize(
        operation: Operation,
        endpoint: HandlerMethod,
    ): Operation {
        operation.security = permissionsOf(endpoint).map { SecurityRequirement().addList(BEARER, it) }
        // A function that returns Unit is described with a body, which a 204 cannot have.
        operation.responses["204"]?.content = null
        operation.parameters
            .orEmpty()
            .filter { it.name == TotalCount.PREFER }
            .forEach { it.description = "With return=total-count the page says how many entries the list has." }
        operation.responses
            .filterKeys { it.startsWith("4") || it.startsWith("5") }
            .values
            .forEach { it.content = problem() }
        operation.responses.addApiResponse(
            ApiResponses.DEFAULT,
            ApiResponse().description("The request was refused.").content(problem()),
        )
        return operation
    }

    override fun customise(description: OpenAPI) {
        description.schema(
            PROBLEM,
            ObjectSchema()
                .description("A problem document of RFC 9457; what else it carries depends on its code.")
                .addProperty("type", StringSchema().format(URI))
                .addProperty("title", StringSchema())
                .addProperty("status", IntegerSchema())
                .addProperty("code", StringSchema().description("The key of the message to show.")),
        )
        val used = headersIn(description)
        DESCRIBED_WHEN_REFERRED_TO.filterKeys { "#/components/headers/$it" in used }.forEach { (name, header) ->
            description.components.addHeaders(name, header)
        }
        sayWhichFieldsAreLanguageTags(description)
    }

    private fun headersIn(description: OpenAPI): Set<String> =
        description.paths
            .orEmpty()
            .values
            .asSequence()
            .flatMap { it.readOperations() }
            .flatMap { it.responses.values }
            .flatMap { it.headers.orEmpty().values }
            .mapNotNull { it.`$ref` }
            .toSet()

    private fun sayWhichFieldsAreLanguageTags(description: OpenAPI) {
        val fields =
            description.components.schemas.values
                .mapNotNull { it.properties?.get(LANGUAGE) }
        val parameters =
            description.paths
                .orEmpty()
                .values
                .asSequence()
                .flatMap { it.readOperations() }
                .flatMap { it.parameters.orEmpty() }
                .filter { it.name == LANGUAGE }
                .mapNotNull { it.schema }
        (fields + parameters).forEach { it.format = "bcp47" }
    }

    private fun permissionsOf(endpoint: HandlerMethod): List<String> {
        if (endpoint.annotation<PublicEndpoint>() != null) return emptyList()

        val rule = endpoint.annotation<PreAuthorize>()?.value.orEmpty()
        return PERMISSION_IN_QUOTES
            .findAll(rule)
            .map { it.groupValues[1] }
            .ifEmpty { sequenceOf(ANYONE_SIGNED_IN) }
            .toList()
    }

    private inline fun <reified A : Annotation> HandlerMethod.annotation(): A? =
        AnnotatedElementUtils.findMergedAnnotation(method, A::class.java)
            ?: AnnotatedElementUtils.findMergedAnnotation(beanType, A::class.java)

    private fun problem(): Content =
        Content().addMediaType(
            "application/problem+json",
            MediaType().schema(Schema<Any>().`$ref`("#/components/schemas/$PROBLEM")),
        )

    companion object {
        const val BEARER = "bearer-jwt"

        private val PERMISSION_IN_QUOTES = Regex("'([^']+)'")

        private const val ANYONE_SIGNED_IN = "uid"
        private const val PROBLEM = "Problem"
        private const val LANGUAGE = "language"
        private const val URI = "uri"

        private val DESCRIBED_WHEN_REFERRED_TO =
            mapOf(
                "ETag" to
                    Header()
                        .description("The version of the resource; a change sends it back in If-Match.")
                        .schema(StringSchema()),
                "Location" to
                    Header()
                        .description("The address of what was created.")
                        .schema(StringSchema().format(URI)),
            )
    }
}
