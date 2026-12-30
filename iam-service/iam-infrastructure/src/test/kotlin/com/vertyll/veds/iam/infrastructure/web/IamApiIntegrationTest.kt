package com.vertyll.veds.iam.infrastructure.web

import com.jayway.jsonpath.JsonPath
import com.vertyll.veds.iam.infrastructure.IntegrationTestBase
import com.vertyll.veds.iam.infrastructure.RecordingIdentityProvider
import com.vertyll.veds.shared.messaging.kafka.persistence.outbox.OutboxRepository
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.net.URI
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@AutoConfigureMockMvc
@Import(IamApiIntegrationTest.IdentityProvider::class)
internal class IamApiIntegrationTest(
    private val mockMvc: MockMvc,
    private val identityProvider: RecordingIdentityProvider,
    private val outbox: OutboxRepository,
) : IntegrationTestBase() {
    @TestConfiguration
    class IdentityProvider {
        @Bean
        @Primary
        fun recordingIdentityProvider() = RecordingIdentityProvider()
    }

    private val personId = UUID.randomUUID()
    private val personEmail = "$personId@example.com"

    private fun MockHttpServletRequestBuilder.asPerson() =
        with(
            jwt().jwt { token ->
                token
                    .subject(personId.toString())
                    .claim("email", personEmail)
                    .claim("given_name", "Ada")
                    .claim("family_name", "Lovelace")
            },
        )

    private fun MockHttpServletRequestBuilder.asAdmin() = with(jwt().authorities(SimpleGrantedAuthority("ROLE_ADMIN")))

    private fun MockHttpServletRequestBuilder.json(body: String) = contentType(MediaType.APPLICATION_JSON).content(body)

    private fun signIn(): ResultActions = mockMvc.perform(get("/auth/me").asPerson()).andExpect(status().isOk)

    private fun signedInUserId(): Any = JsonPath.read(signIn().andReturn().response.contentAsString, "$.id")

    private fun aRoleName() = "ROLE_${UUID.randomUUID().toString().take(8).uppercase().replace('-', '_')}"

    private fun createRole(name: String) =
        mockMvc
            .perform(
                post("/roles")
                    .asAdmin()
                    .json("""{"name":"$name","description":"A role","permissions":[],"scope":"GLOBAL"}"""),
            ).andExpect(status().isCreated)

    @Test
    fun `a first sign-in provisions the person and announces them`() {
        signIn()
            .andExpect(jsonPath("$.email").value(personEmail))
            .andExpect(jsonPath("$.first_name").value("Ada"))

        assertEquals(1, outbox.findAll().count { it.topic == "user-registered" && it.key == personId.toString() })
    }

    @Test
    fun `a second sign-in changes nothing`() {
        val first = signIn().andReturn().response.contentAsString

        val second = signIn().andReturn().response.contentAsString

        assertEquals(JsonPath.read<Any>(first, "$.id"), JsonPath.read<Any>(second, "$.id"))
    }

    @Test
    fun `a signed-in person reads their permissions`() {
        signIn()

        mockMvc.perform(get("/auth/me/permissions").asPerson()).andExpect(status().isOk)
    }

    @Test
    fun `a person edits their own profile and the change is announced`() {
        signIn()

        mockMvc
            .perform(put("/users/me").asPerson().json("""{"first_name":"Augusta","last_name":"King","address":"London"}"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.first_name").value("Augusta"))

        assertTrue(outbox.findAll().any { it.topic == "user-profile-updated" && it.key == personId.toString() })
    }

    @Test
    fun `the spaces around what a person types are not kept`() {
        signIn()

        mockMvc
            .perform(put("/users/me").asPerson().json("""{"first_name":" Augusta ","last_name":"King ","address":"  "}"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.first_name").value("Augusta"))
            .andExpect(jsonPath("$.last_name").value("King"))
            .andExpect(jsonPath("$.address").isEmpty)
    }

    @Test
    fun `an administrator finds a person by id and by address`() {
        val id = signedInUserId()

        mockMvc
            .perform(get("/users/{id}", id).asAdmin())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.email").value(personEmail))
        mockMvc.perform(get("/users/{id}", "nobody").asAdmin()).andExpect(status().isNotFound)
        mockMvc
            .perform(get("/users").asAdmin())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items").isNotEmpty)
            .andExpect(jsonPath("$.first").value("https://api.veds.test/users"))
    }

    @Test
    fun `an administrator edits someone else's profile`() {
        val id = signedInUserId()

        mockMvc
            .perform(put("/users/{id}", id).asAdmin().json("""{"first_name":"Augusta","last_name":"King"}"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.last_name").value("King"))
    }

    @Test
    fun `someone without the permission sees no users`() {
        mockMvc.perform(get("/users").asPerson()).andExpect(status().isForbidden)
    }

    @Test
    fun `a role is created, read, changed and deleted, in Keycloak too`() {
        val name = aRoleName()

        createRole(name).andExpect(header().string(HttpHeaders.LOCATION, "https://api.veds.test/roles/$name"))

        mockMvc
            .perform(get("/roles/{name}", name).asAdmin())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value(name))
        mockMvc.perform(get("/roles").asAdmin()).andExpect(status().isOk)
        mockMvc
            .perform(put("/roles/{name}", name).asAdmin().json("""{"description":"Changed","permissions":[]}"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.description").value("Changed"))
        mockMvc.perform(delete("/roles/{name}", name).asAdmin()).andExpect(status().is2xxSuccessful)

        mockMvc.perform(get("/roles/{name}", name).asAdmin()).andExpect(status().isNotFound)
        assertTrue("createRole $name" in identityProvider.calls)
        assertTrue("deleteRole $name" in identityProvider.calls)
    }

    @Test
    fun `an optional field may be left out, and a required one is named`() {
        mockMvc
            .perform(post("/roles").asAdmin().json("""{"name":"${aRoleName()}"}"""))
            .andExpect(status().isCreated)

        listOf("{}", """{"name":null}""").forEach { body ->
            mockMvc
                .perform(post("/roles").asAdmin().json(body))
                .andExpect(status().isBadRequest)
                .andExpect(jsonPath("$.fields.name").value("common.invalidValue"))
        }
    }

    @Test
    fun `a role is given to a person and taken back`() {
        val id = signedInUserId()
        val name = aRoleName()
        createRole(name)

        mockMvc
            .perform(put("/users/{userId}/roles/{role}", id, name).asAdmin())
            .andExpect(status().is2xxSuccessful)
        mockMvc
            .perform(get("/users/{userId}/roles", id).asAdmin())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items[?(@.name == '$name')]").isNotEmpty)
        mockMvc
            .perform(delete("/users/{userId}/roles/{role}", id, name).asAdmin())
            .andExpect(status().is2xxSuccessful)

        assertTrue("assignRole $name" in identityProvider.calls)
        assertTrue("removeRole $name" in identityProvider.calls)
    }

    @Test
    fun `a catalogue with an unknown scope is refused`() {
        mockMvc
            .perform(
                post("/internal/authz/catalogue").json(
                    """{"module":"odd","permissions":[{"name":"ODD_READ","scope":"NO_SUCH_SCOPE"}],"stock_roles":[]}""",
                ),
            ).andExpect(status().isBadRequest)
    }

    @Test
    fun `people are found page by page, each with their roles`() {
        val name = "Page${UUID.randomUUID().toString().take(8)}"
        repeat(3) { number ->
            mockMvc
                .perform(
                    get("/auth/me").with(
                        jwt().jwt { token ->
                            token
                                .subject(UUID.randomUUID().toString())
                                .claim("email", "$name-$number@example.com")
                                .claim("given_name", name)
                                .claim("family_name", "Lovelace")
                        },
                    ),
                ).andExpect(status().isOk)
        }

        val first = page("/users?q=$name&limit=2")
        assertEquals(3, JsonPath.read(first, "$.total"))
        val second = page(JsonPath.read<String>(first, "$.next").removePrefix("https://api.veds.test"))

        val emails = listOf(first, second).flatMap { JsonPath.read<List<String>>(it, "$.items[*].email") }
        assertEquals(List(3) { "$name-$it@example.com".lowercase() }, emails.map { it.lowercase() })
    }

    private fun page(link: String): String =
        mockMvc
            .perform(get(URI(link)).header("Prefer", "return=total-count").asAdmin())
            .andExpect(status().isOk)
            .andReturn()
            .response.contentAsString
}
