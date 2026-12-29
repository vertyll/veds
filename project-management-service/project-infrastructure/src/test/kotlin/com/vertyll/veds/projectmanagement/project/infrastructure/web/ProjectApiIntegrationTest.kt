package com.vertyll.veds.projectmanagement.project.infrastructure.web

import com.jayway.jsonpath.JsonPath
import com.vertyll.veds.projectmanagement.project.infrastructure.IntegrationTestBase
import org.junit.jupiter.api.Test
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@AutoConfigureMockMvc
internal class ProjectApiIntegrationTest(
    private val mockMvc: MockMvc,
) : IntegrationTestBase() {
    private val ownerId = UUID.randomUUID()

    private fun MockHttpServletRequestBuilder.signedInAsOwner() =
        with(
            jwt().jwt { token ->
                token
                    .subject(ownerId.toString())
                    .claim("email", "owner@example.com")
                    .claim("given_name", "Ada")
                    .claim("family_name", "Lovelace")
            },
        )

    private fun MockHttpServletRequestBuilder.asOwner() = signedInAsOwner().header(HttpHeaders.ACCEPT_LANGUAGE, "en")

    private fun MockHttpServletRequestBuilder.asStranger() =
        with(
            jwt().jwt { token ->
                token
                    .subject(UUID.randomUUID().toString())
                    .claim("email", "stranger@example.com")
                    .claim("given_name", "Sam")
                    .claim("family_name", "Stranger")
            },
        ).header(HttpHeaders.ACCEPT_LANGUAGE, "en")

    private fun MockHttpServletRequestBuilder.json(body: String) = contentType(MediaType.APPLICATION_JSON).content(body)

    private fun createdId(request: MockHttpServletRequestBuilder): String =
        JsonPath.read(
            mockMvc
                .perform(request)
                .andExpect(status().isCreated)
                .andReturn()
                .response.contentAsString,
            "$.id",
        )

    private fun bodyOf(request: MockHttpServletRequestBuilder): String =
        mockMvc
            .perform(request)
            .andExpect(status().is2xxSuccessful)
            .andReturn()
            .response.contentAsString

    private fun aProject(name: String = "Apollo"): String =
        createdId(post("/projects").asOwner().json("""{"name":"$name","description":"To the moon"}"""))

    private fun inProgress(color: String) = labelled(color).replaceFirst("{", """{"stage":"IN_PROGRESS",""")

    private fun labelled(color: String) =
        """{"color":"$color","translations":[{"language":"en","name":"Label"},{"language":"pl","name":"Etykieta"}]}"""

    @Test
    fun `a created project is read back and listed for its owner`() {
        val projectId = aProject("Findable")

        mockMvc
            .perform(get("/projects/{id}", projectId).asOwner())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("Findable"))
        mockMvc.perform(get("/projects/{id}/details", projectId).asOwner()).andExpect(status().isOk)
        mockMvc
            .perform(get("/projects").asOwner().param("q", "Findable"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items[0].name").value("Findable"))
    }

    @Test
    fun `a project without a name is refused`() {
        mockMvc.perform(post("/projects").asOwner().json("""{"name":""}""")).andExpect(status().isBadRequest)
    }

    @Test
    fun `a project is renamed by its owner`() {
        val projectId = aProject()

        mockMvc
            .perform(put("/projects/{id}", projectId).asOwner().json("""{"name":" Artemis ","description":"  "}"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("Artemis"))
            .andExpect(jsonPath("$.description").isEmpty)
    }

    @Test
    fun `someone outside a private project cannot change it`() {
        val projectId = aProject()

        mockMvc
            .perform(put("/projects/{id}", projectId).asStranger().json("""{"name":"Hijacked"}"""))
            .andExpect(status().is4xxClientError)
    }

    @Test
    fun `an archived project leaves the active list`() {
        val projectId = aProject("Finished")

        mockMvc.perform(delete("/projects/{id}", projectId).asOwner()).andExpect(status().is2xxSuccessful)

        mockMvc
            .perform(get("/projects").asOwner().param("q", "Finished"))
            .andExpect(jsonPath("$.items").isEmpty)
    }

    @Test
    fun `a category is added, changed, listed and removed`() {
        val projectId = aProject()

        val categoryId =
            createdId(post("/projects/{id}/categories", projectId).asOwner().json(labelled("#ff0000")))
        mockMvc
            .perform(
                put("/projects/{id}/categories/{categoryId}", projectId, categoryId)
                    .asOwner()
                    .json(labelled("#00ff00")),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.color").value("#00ff00"))
        mockMvc
            .perform(get("/projects/{id}/categories", projectId).asOwner())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items[?(@.color == '#00ff00')]").isNotEmpty)
        mockMvc
            .perform(delete("/projects/{id}/categories/{categoryId}", projectId, categoryId).asOwner())
            .andExpect(status().is2xxSuccessful)

        mockMvc
            .perform(get("/projects/{id}/categories", projectId).asOwner())
            .andExpect(jsonPath("$.items[?(@.color == '#00ff00')]").isEmpty)
    }

    @Test
    fun `a name is read in the language the request prefers, and in the first supported one when it names none`() {
        val projectId = aProject()
        createdId(post("/projects/{id}/categories", projectId).asOwner().json(labelled("#ff0000")))

        mapOf("pl;q=0.5, en-US" to "Label", "de, pl;q=0.5" to "Etykieta", "de" to "Etykieta", null to "Etykieta")
            .forEach { (acceptLanguage, name) ->
                val request = get("/projects/{id}/categories", projectId).signedInAsOwner()
                acceptLanguage?.let { request.header(HttpHeaders.ACCEPT_LANGUAGE, it) }

                mockMvc.perform(request).andExpect(status().isOk).andExpect(jsonPath("$.items[0].name").value(name))
            }
    }

    @Test
    fun `a status is added, changed, listed and removed`() {
        val projectId = aProject()

        val statusId = createdId(post("/projects/{id}/statuses", projectId).asOwner().json(inProgress("#111111")))
        mockMvc
            .perform(
                put("/projects/{id}/statuses/{statusId}", projectId, statusId)
                    .asOwner()
                    .json(inProgress("#222222")),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.color").value("#222222"))
        mockMvc
            .perform(get("/projects/{id}/statuses", projectId).asOwner())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items[?(@.color == '#222222')]").isNotEmpty)
        mockMvc
            .perform(delete("/projects/{id}/statuses/{statusId}", projectId, statusId).asOwner())
            .andExpect(status().is2xxSuccessful)

        mockMvc
            .perform(get("/projects/{id}/statuses", projectId).asOwner())
            .andExpect(jsonPath("$.items[?(@.color == '#222222')]").isEmpty)
    }

    @Test
    fun `the statuses are listed in the order the project puts them in`() {
        val projectId = aProject()
        val first = createdId(post("/projects/{id}/statuses", projectId).asOwner().json(inProgress("#111111")))
        val second = createdId(post("/projects/{id}/statuses", projectId).asOwner().json(inProgress("#222222")))

        mockMvc
            .perform(put("/projects/{id}/statuses/order", projectId).asOwner().json("""{"status_ids":["$second","$first"]}"""))
            .andExpect(status().isNoContent)

        mockMvc
            .perform(get("/projects/{id}/statuses", projectId).asOwner())
            .andExpect(jsonPath("$.items[0].color").value("#222222"))
            .andExpect(jsonPath("$.items[1].color").value("#111111"))
    }

    @Test
    fun `a list has the names in one language, and the form of a project the texts in every language`() {
        val projectId = aProject()
        val described =
            """"color":"#333333","translations":[""" +
                """{"language":"en","name":"Label","description":"Described"},{"language":"pl","name":"Etykieta"}]"""
        val expected =
            setOf(
                mapOf("language" to "en", "name" to "Label", "description" to "Described"),
                mapOf("language" to "pl", "name" to "Etykieta", "description" to null),
            )

        for ((collection, body) in mapOf("categories" to "{$described}", "statuses" to """{"stage":"TODO",$described}""")) {
            val created = bodyOf(post("/projects/{id}/$collection", projectId).asOwner().json(body))
            val listed =
                bodyOf(get("/projects/{id}/$collection", projectId).signedInAsOwner().header(HttpHeaders.ACCEPT_LANGUAGE, "pl"))
            val form = bodyOf(get("/projects/{id}/form", projectId).asOwner())

            assertEquals(expected, JsonPath.read<List<Map<String, Any?>>>(created, "$.translations").toSet())
            assertEquals("Etykieta", JsonPath.read(listed, "$.items[0].name"))
            assertEquals("pl", JsonPath.read(listed, "$.items[0].language"))
            assertFalse("translations" in JsonPath.read<Map<String, Any?>>(listed, "$.items[0]"))
            assertEquals(expected, JsonPath.read<List<Map<String, Any?>>>(form, "$.$collection[0].translations").toSet())
        }
    }

    @Test
    fun `the owner is a member and reads their permissions`() {
        val projectId = aProject()

        mockMvc
            .perform(get("/projects/{id}/users", projectId).asOwner())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items").isNotEmpty)
        mockMvc
            .perform(get("/projects/{id}/users/me/permissions", projectId).asOwner())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items").isNotEmpty)
    }
}
