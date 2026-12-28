package com.vertyll.veds.shared.web.openapi

import io.swagger.v3.core.converter.ModelConverters
import org.junit.jupiter.api.Test
import org.springframework.mock.env.MockEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SharedOpenApiAutoConfigurationTest {
    private val configuration = SharedOpenApiAutoConfiguration()

    private fun environment(applicationName: String? = null) =
        MockEnvironment().apply { if (applicationName != null) setProperty("spring.application.name", applicationName) }

    private fun properties() = SharedOpenApiProperties(API_ID)

    @Test
    fun `says which API it is and who it is for`() {
        val info = configuration.sharedOpenApi(properties(), environment("iam-service")).info

        assertEquals(mapOf<String, Any>("x-api-id" to API_ID, "x-audience" to "component-internal"), info.extensions)
        assertNotNull(info.contact)
    }

    /**
     * Left to spring doc's defaults every service publishes a document called `OpenAPI definition`,
     * so no two of them can be told apart in a browser tab or a generated client.
     */
    @Test
    fun `names the document after the service when nothing is configured`() {
        val api = configuration.sharedOpenApi(properties(), environment("iam-service"))

        assertEquals("iam-service", api.info.title)
        assertTrue(api.info.description.contains("iam-service"))
    }

    @Test
    fun `prefers an explicitly configured title and version`() {
        val api =
            configuration.sharedOpenApi(
                SharedOpenApiProperties(API_ID, title = "Identity API", version = "2.1.0", description = "Custom"),
                environment("iam-service"),
            )

        assertEquals("Identity API", api.info.title)
        assertEquals("2.1.0", api.info.version)
        assertEquals("Custom", api.info.description)
    }

    /**
     * Almost every endpoint requires a JWT. Without the scheme Swagger UI shows no Authorize
     * button, which makes "Try it out" useless against a running service.
     */
    @Test
    fun `declares a bearer JWT scheme and applies it to the document`() {
        val api = configuration.sharedOpenApi(properties(), environment("file-service"))

        val scheme = api.components.securitySchemes["bearer-jwt"]
        assertNotNull(scheme)
        assertEquals("bearer", scheme.scheme)
        assertEquals("JWT", scheme.bearerFormat)
        assertTrue(api.security.single().containsKey("bearer-jwt"))
    }

    @Test
    fun `falls back to a generic name when the application is unnamed`() {
        val api = configuration.sharedOpenApi(properties(), environment())

        assertEquals("veds-service", api.info.title)
    }

    @Test
    fun `names the fields as the API writes them`() {
        val converters = ModelConverters().apply { addConverter(configuration.modelResolver()) }

        assertEquals(
            setOf("start_date"),
            converters
                .read(Described::class.java)
                .getValue("Described")
                .properties.keys,
        )
    }

    private data class Described(
        val startDate: String,
    )

    private companion object {
        private const val API_ID = "d0184f38-b98d-11e7-9c56-68f728c1ba70"
    }
}
