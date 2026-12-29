package com.vertyll.veds.shared.web.openapi

import com.vertyll.veds.shared.web.security.PublicEndpoint
import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.Operation
import io.swagger.v3.oas.models.media.Content
import io.swagger.v3.oas.models.media.MediaType
import io.swagger.v3.oas.models.responses.ApiResponse
import io.swagger.v3.oas.models.responses.ApiResponses
import org.junit.jupiter.api.Test
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.method.HandlerMethod
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OperationDescriptionsTest {
    private val descriptions = OperationDescriptions()

    @Test
    fun `any one of the permissions an endpoint names is enough`() {
        assertEquals(listOf("USERS_VIEW", "USERS_EDIT"), permissionsOf("restricted"))
    }

    @Test
    fun `an endpoint that names no permission is for anyone signed in`() {
        assertEquals(listOf("uid"), permissionsOf("signedIn"))
    }

    @Test
    fun `a public endpoint asks for nothing`() {
        assertTrue(permissionsOf("open").isEmpty())
    }

    @Test
    fun `a refusal is a problem document and an answer stays what it was`() {
        val answer = Content().addMediaType("application/json", MediaType())
        val responses =
            ApiResponses()
                .addApiResponse("200", ApiResponse().content(answer))
                .addApiResponse("204", ApiResponse().content(answer))
                .addApiResponse("409", ApiResponse().content(answer))

        descriptions.customize(Operation().responses(responses), endpoint("open"))

        assertEquals(setOf("application/json"), responses.getValue("200").content.keys)
        assertNull(responses.getValue("204").content)
        for (refusal in listOf("409", "default")) {
            assertEquals(setOf("application/problem+json"), responses.getValue(refusal).content.keys, refusal)
        }
    }

    @Test
    fun `the problem document the refusals point to is described`() {
        val description = OpenAPI().components(Components().schemas(mutableMapOf()))

        descriptions.customise(description)

        assertTrue(
            "code" in
                description.components.schemas
                    .getValue("Problem")
                    .properties,
        )
    }

    private fun permissionsOf(name: String): List<String> =
        descriptions
            .customize(Operation().responses(ApiResponses()), endpoint(name))
            .security
            .flatMap { it.getValue("bearer-jwt") }

    private fun endpoint(name: String) = HandlerMethod(Endpoints(), name)

    @Suppress("unused")
    private class Endpoints {
        @PreAuthorize("@authz.has('USERS_VIEW') or @authz.has('USERS_EDIT')")
        fun restricted() {
            // Only its annotations are read.
        }

        fun signedIn() {
            // Only its annotations are read.
        }

        @PublicEndpoint("A test calls it.")
        fun open() {
            // Only its annotations are read.
        }
    }
}
