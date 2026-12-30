package com.vertyll.veds.projectmanagement.task.infrastructure.web

import com.vertyll.veds.projectmanagement.task.infrastructure.IntegrationTestBase
import org.junit.jupiter.api.Test
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID

@AutoConfigureMockMvc
internal class ProblemDetailContractTest(
    private val mockMvc: MockMvc,
) : IntegrationTestBase() {
    private fun caller() = jwt().jwt { it.subject(UUID.randomUUID().toString()).claim("email", "caller@example.com") }

    @Test
    fun `a refusal is an RFC 9457 problem document naming the catalogue key`() {
        mockMvc
            .perform(get("/tasks/{id}", UUID.randomUUID()).header(HttpHeaders.ACCEPT_LANGUAGE, "pl").with(caller()))
            .andExpect(status().isNotFound)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.type").value("https://github.com/vertyll/veds/blob/main/docs/problems.md#task-not-found"))
            .andExpect(jsonPath("$.title").value("Task not found"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.code").value("task.notFound"))
            .andExpect(jsonPath("$.instance").doesNotExist())
            .andExpect(jsonPath("$.detail").doesNotExist())
            .andExpect(jsonPath("$.properties").doesNotExist())
    }

    @Test
    fun `a validation refusal names the fields that were rejected`() {
        mockMvc
            .perform(
                post("/projects/{projectId}/tasks", UUID.randomUUID())
                    .with(caller())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"name":"","story_points":-1}"""),
            ).andExpect(status().isBadRequest)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.code").value("common.validationFailed"))
            .andExpect(jsonPath("$.fields.name").value("validation.task.nameRequired"))
            .andExpect(jsonPath("$.fields.story_points").value("validation.task.pointsNegative"))
    }

    @Test
    fun `a task name longer than its limit is refused by its own message`() {
        mockMvc
            .perform(
                post("/projects/{projectId}/tasks", UUID.randomUUID())
                    .with(caller())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"name":"${"a".repeat(256)}"}"""),
            ).andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.fields.name").value("validation.task.nameTooLong"))
    }

    @Test
    fun `an unauthenticated caller is refused in the same shape`() {
        mockMvc
            .perform(get("/tasks/{id}", UUID.randomUUID()).header(HttpHeaders.ACCEPT_LANGUAGE, "pl"))
            .andExpect(status().isUnauthorized)
            .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.code").value("common.notAuthenticated"))
            .andExpect(jsonPath("$.properties").doesNotExist())
    }

    @Test
    fun `a path nothing serves is a 404, not a 500`() {
        mockMvc
            .perform(get("/tasks/no-such-endpoint/at-all").header(HttpHeaders.ACCEPT_LANGUAGE, "pl").with(caller()))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `an unreadable body is refused without inventing an empty field list`() {
        mockMvc
            .perform(
                post("/projects/{projectId}/tasks", UUID.randomUUID())
                    .with(caller())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":"),
            ).andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("common.validationFailed"))
            .andExpect(jsonPath("$.fields").doesNotExist())
    }

    @Test
    fun `a field the API does not know is refused`() {
        mockMvc
            .perform(
                post("/projects/{projectId}/tasks", UUID.randomUUID())
                    .with(caller())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""{"name":"Plan","nmae":"Plan"}"""),
            ).andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("common.validationFailed"))
            .andExpect(jsonPath("$.fields.nmae").value("common.invalidValue"))
    }

    @Test
    fun `the description says what an endpoint asks for and how it refuses`() {
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.paths['/tasks/{taskId}'].get.security[0].bearer-jwt[0]").value("uid"))
            .andExpect(
                jsonPath("$.paths['/tasks/{taskId}'].get.responses.default.content['application/problem+json'].schema['\$ref']")
                    .value("#/components/schemas/Problem"),
            ).andExpect(
                jsonPath("$.paths['/projects/{projectId}/tasks'].post.responses['409'].content['application/problem+json']").exists(),
            ).andExpect(jsonPath("$.paths['/projects/{projectId}/tasks'].post.responses['201'].content").exists())
            .andExpect(jsonPath("$.paths['/tasks/{taskId}'].get.responses['200'].headers.ETag['\$ref']").value("#/components/headers/ETag"))
            .andExpect(jsonPath("$.components.headers.ETag.description").exists())
            .andExpect(jsonPath("$.components.schemas.TaskStatusView.properties.language.format").value("bcp47"))
    }

    @Test
    fun `a success is the payload itself`() {
        mockMvc
            .perform(get("/projects/{projectId}/task-permissions", UUID.randomUUID()).with(caller()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data").doesNotExist())
            .andExpect(jsonPath("$.message").doesNotExist())
            .andExpect(jsonPath("$.timestamp").doesNotExist())
    }
}
