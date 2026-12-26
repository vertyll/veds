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
            .andExpect(jsonPath("$.type").value("urn:veds:error:task.notFound"))
            .andExpect(jsonPath("$.title").value("Not Found"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.code").value("task.notFound"))
            .andExpect(jsonPath("$.instance").exists())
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
    fun `a success is the payload itself`() {
        mockMvc
            .perform(get("/projects/{projectId}/task-permissions", UUID.randomUUID()).with(caller()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data").doesNotExist())
            .andExpect(jsonPath("$.message").doesNotExist())
            .andExpect(jsonPath("$.timestamp").doesNotExist())
    }
}
