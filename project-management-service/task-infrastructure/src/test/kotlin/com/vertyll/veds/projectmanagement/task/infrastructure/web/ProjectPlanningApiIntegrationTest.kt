@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.infrastructure.web

import com.jayway.jsonpath.JsonPath
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.task.infrastructure.IntegrationTestBase
import com.vertyll.veds.projectmanagement.task.infrastructure.ProjectSeed
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

@AutoConfigureMockMvc
internal class ProjectPlanningApiIntegrationTest(
    private val mockMvc: MockMvc,
    private val seed: ProjectSeed,
) : IntegrationTestBase() {
    private val ownerId: UUID = Uuid.generateV7().toJavaUuid()
    private lateinit var projectId: UUID
    private lateinit var todo: UUID
    private lateinit var done: UUID

    private fun MockHttpServletRequestBuilder.asOwner() =
        with(
            jwt().jwt { token ->
                token
                    .subject(ownerId.toString())
                    .claim("email", "owner@example.com")
                    .claim("given_name", "Ada")
                    .claim("family_name", "Lovelace")
            },
        ).header(HttpHeaders.ACCEPT_LANGUAGE, "en")

    private fun MockHttpServletRequestBuilder.json(body: String) = contentType(MediaType.APPLICATION_JSON).content(body)

    private fun MvcResult.id(): String = JsonPath.read(response.contentAsString, "$.id")

    private fun created(
        path: String,
        body: String,
    ): String =
        mockMvc
            .perform(post(path, projectId).asOwner().json(body))
            .andExpect(status().isCreated)
            .andReturn()
            .id()

    private fun aTask(body: String): String = created("/projects/{projectId}/tasks", body)

    @BeforeEach
    fun seedTheProject() {
        projectId = seed.project(ownerId = ownerId)
        seed.member(projectId, ownerId, seed.role("PLANNER", unrestricted = true))
        todo = seed.status(projectId, "To do", stage = StatusStage.TODO, position = 0)
        done = seed.status(projectId, "Done", stage = StatusStage.DONE, position = 1)
        seed.user(ownerId, "owner@example.com", firstName = "Ada", lastName = "Lovelace")
    }

    @Test
    fun `a sprint is planned, filled, started, burned down and completed`() {
        val sprint = created("/projects/{projectId}/sprints", """{"name":"Sprint 1","goal":"Ship"}""")
        val finished = aTask("""{"name":"Finished","type":"STORY","story_points":3,"sprint":{"id":"$sprint"},"status":{"id":"$todo"}}""")
        val unfinished = aTask("""{"name":"Unfinished","story_points":5,"sprint":{"id":"$sprint"},"status":{"id":"$todo"}}""")
        val today = LocalDate.now(ZoneOffset.UTC)

        mockMvc
            .perform(
                put("/sprints/{id}/activation", sprint).asOwner().json("""{"start_date":"$today","end_date":"${today.plusDays(13)}"}"""),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.committed_points").value(8))
        mockMvc
            .perform(
                put("/tasks/{id}/placement", finished).asOwner().json("""{"status":{"id":"$done"},"sprint":{"id":"$sprint"}}"""),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.completed_at").isNotEmpty)
        mockMvc
            .perform(get("/sprints/{id}/burndown", sprint).asOwner())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.days.length()").value(14))
            .andExpect(jsonPath("$.days[0].remaining_points").value(5))
        mockMvc
            .perform(put("/sprints/{id}/completion", sprint).asOwner().json("{}"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.outcome.completed_points").value(3))
        mockMvc
            .perform(get("/tasks/{id}", unfinished).asOwner())
            .andExpect(jsonPath("$.sprint").value(null))
        mockMvc
            .perform(get("/projects/{projectId}/sprints", projectId).asOwner())
            .andExpect(jsonPath("$.items[0].state").value("COMPLETED"))
    }

    @Test
    fun `a sprint that ends before it starts is refused`() {
        mockMvc
            .perform(
                post("/projects/{projectId}/sprints", projectId)
                    .asOwner()
                    .json("""{"name":"Backwards","start_date":"2026-02-01","end_date":"2026-01-01"}"""),
            ).andExpect(status().isBadRequest)
    }

    @Test
    fun `an epic in a sprint is refused`() {
        mockMvc
            .perform(
                post("/projects/{projectId}/tasks", projectId)
                    .asOwner()
                    .json("""{"name":"Epic","type":"EPIC","sprint":{"id":"${UUID.randomUUID()}"}}"""),
            ).andExpect(status().is4xxClientError)
    }

    @Test
    fun `linked tasks name each other from both ends`() {
        val blocker = aTask("""{"name":"Blocker"}""")
        val blocked = aTask("""{"name":"Blocked"}""")

        mockMvc
            .perform(post("/tasks/{id}/links", blocker).asOwner().json("""{"target":{"id":"$blocked"},"type":"BLOCKS"}"""))
            .andExpect(status().isCreated)

        val seen =
            mockMvc
                .perform(get("/tasks/{id}", blocked).asOwner())
                .andExpect(jsonPath("$.links[0].outward").value(false))
                .andExpect(jsonPath("$.links[0].task.name").value("Blocker"))
                .andReturn()
        val linkId: String = JsonPath.read(seen.response.contentAsString, "$.links[0].id")
        mockMvc.perform(delete("/task-links/{id}", linkId).asOwner()).andExpect(status().isNoContent)
        mockMvc.perform(get("/tasks/{id}", blocker).asOwner()).andExpect(jsonPath("$.links").isEmpty)
    }

    @Test
    fun `the summary, the time register and the caller's own tasks agree on what was done`() {
        val epic = aTask("""{"name":"Epic","type":"EPIC"}""")
        val task =
            aTask(
                """
                {"name":"Work","epic":{"id":"$epic"},"story_points":2,"estimated_duration":"PT2H",
                 "status":{"id":"$todo"},"assignees":[{"id":"$ownerId"}]}
                """.trimIndent(),
            )
        mockMvc
            .perform(post("/tasks/{id}/work-log-entries", task).asOwner().json("""{"duration":"PT1H30M","work_date":"2026-01-05"}"""))
            .andExpect(status().isCreated)

        mockMvc
            .perform(get("/projects/{projectId}/summary", projectId).asOwner())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.worked_duration").value("PT1H30M"))
            .andExpect(jsonPath("$.estimated_duration").value("PT2H"))
            .andExpect(jsonPath("$.epics[0].points").value(2))
            .andExpect(jsonPath("$.by_assignee[0].user.display_name").value("Ada Lovelace"))
        mockMvc
            .perform(
                get("/projects/{projectId}/work-log-entries", projectId)
                    .asOwner()
                    .param("from", "2026-01-01")
                    .param("to", "2026-01-31")
                    .param("author_id", ownerId.toString()),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.total_duration").value("PT1H30M"))
            .andExpect(jsonPath("$.entries.items[0].task.name").value("Work"))
        mockMvc
            .perform(get("/tasks/assigned-to-me").header("Prefer", "return=total-count").asOwner())
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items[0].task.name").value("Work"))
            .andExpect(jsonPath("$.items[0].project.name").value("Apollo"))
            .andExpect(jsonPath("$.total").value(1))
    }

    @Test
    fun `a status that comes to stand for finished work completes its tasks`() {
        val task = aTask("""{"name":"Waiting","status":{"id":"$todo"}}""")

        mockMvc
            .perform(
                put("/projects/{projectId}/statuses/{statusId}", projectId, todo)
                    .asOwner()
                    .json(
                        """{"color":"#111111","stage":"DONE","translations":[{"language":"en","name":"A"},{"language":"pl","name":"B"}]}""",
                    ),
            ).andExpect(status().isOk)

        mockMvc.perform(get("/tasks/{id}", task).asOwner()).andExpect(jsonPath("$.task.completed_at").isNotEmpty)
    }
}
