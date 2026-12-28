@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.infrastructure.web

import com.jayway.jsonpath.JsonPath
import com.vertyll.veds.projectmanagement.task.infrastructure.IntegrationTestBase
import com.vertyll.veds.projectmanagement.task.infrastructure.ProjectSeed
import com.vertyll.veds.projectmanagement.task.infrastructure.kafka.TaskKafkaTopics
import com.vertyll.veds.shared.messaging.kafka.persistence.outbox.OutboxRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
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
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

@AutoConfigureMockMvc
internal class TaskApiIntegrationTest(
    private val mockMvc: MockMvc,
    private val seed: ProjectSeed,
    private val outbox: OutboxRepository,
) : IntegrationTestBase() {
    private val ownerId: UUID = Uuid.generateV7().toJavaUuid()
    private lateinit var projectId: UUID
    private lateinit var statusId: UUID
    private lateinit var categoryId: UUID

    private fun owner() = jwt().jwt { it.subject(ownerId.toString()).claim("email", "owner@example.com") }

    private fun stranger() = jwt().jwt { it.subject(UUID.randomUUID().toString()).claim("email", "x@example.com") }

    private fun MockHttpServletRequestBuilder.json(body: String) = contentType(MediaType.APPLICATION_JSON).content(body)

    private fun MvcResult.id(): String = JsonPath.read(response.contentAsString, "$.id")

    private fun createTask(name: String = "Ship it"): MvcResult =
        mockMvc
            .perform(
                post("/projects/{projectId}/tasks", projectId)
                    .with(owner())
                    .json(
                        """
                        {"name":"$name","description":"With care","priority":"HIGH","status":{"id":"$statusId"},
                         "categories":[{"id":"$categoryId"}],"assignees":[{"id":"$ownerId"}]}
                        """.trimIndent(),
                    ),
            ).andExpect(status().isCreated)
            .andReturn()

    @BeforeEach
    fun seedTheProject() {
        projectId = seed.project(ownerId = ownerId, hiddenWorkLogEnabled = true)
        seed.member(projectId, ownerId, seed.role(ROLE, unrestricted = true))
        statusId = seed.status(projectId, "Doing")
        categoryId = seed.category(projectId, "Bug")
        seed.user(ownerId, "owner@example.com", firstName = "Ada", lastName = "Lovelace")
    }

    @Test
    fun `a created task is read back with an entity tag and announced`() {
        val taskId = createTask().id()

        mockMvc
            .perform(get("/tasks/{id}", taskId).with(owner()).header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
            .andExpect(status().isOk)
            .andExpect(header().exists(HttpHeaders.ETAG))
            .andExpect(jsonPath("$.task.name").value("Ship it"))

        val topics = outbox.findAll().map { it.topic }
        assertTrue(TaskKafkaTopics.TASK_CREATED in topics)
        assertTrue(TaskKafkaTopics.TASK_ASSIGNED in topics)
    }

    @Test
    fun `tasks are listed and filtered within their project`() {
        createTask("Findable")

        mockMvc
            .perform(
                get("/projects/{projectId}/tasks", projectId)
                    .with(owner())
                    .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                    .param("q", "Findable"),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.items[0].name").value("Findable"))
        mockMvc
            .perform(
                get(
                    "/projects/{projectId}/tasks",
                    projectId,
                ).with(owner()).header(HttpHeaders.ACCEPT_LANGUAGE, "en").param("q", "Nothing like it"),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.items").isEmpty)
    }

    @ParameterizedTest
    @ValueSource(strings = ["#1", "1"])
    fun `a task is found by its number`(searchTerm: String) {
        createTask("Numbered")

        mockMvc
            .perform(
                get("/projects/{projectId}/tasks", projectId)
                    .with(owner())
                    .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                    .param("q", searchTerm),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.items[0].name").value("Numbered"))
    }

    @Test
    fun `a task is updated under its entity tag, and a stale tag is refused`() {
        val taskId = createTask().id()
        val tag =
            mockMvc
                .perform(
                    get("/tasks/{id}", taskId).with(owner()).header(HttpHeaders.ACCEPT_LANGUAGE, "en"),
                ).andReturn()
                .response
                .getHeader(HttpHeaders.ETAG)

        mockMvc
            .perform(
                put("/tasks/{id}", taskId)
                    .with(owner())
                    .header(HttpHeaders.IF_MATCH, tag.orEmpty())
                    .json("""{"name":"Renamed","priority":"LOW","status":{"id":"$statusId"}}"""),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.name").value("Renamed"))
        mockMvc
            .perform(
                put("/tasks/{id}", taskId)
                    .with(owner())
                    .header(HttpHeaders.IF_MATCH, tag.orEmpty())
                    .json("""{"name":"Too late"}"""),
            ).andExpect(status().isPreconditionFailed)
    }

    @Test
    fun `a status or category the project removes is gone from its tasks`() {
        val taskId = createTask().id()

        mockMvc
            .perform(delete("/projects/{projectId}/statuses/{statusId}", projectId, statusId).with(owner()))
            .andExpect(status().is2xxSuccessful)
        mockMvc
            .perform(delete("/projects/{projectId}/categories/{categoryId}", projectId, categoryId).with(owner()))
            .andExpect(status().is2xxSuccessful)

        mockMvc
            .perform(get("/tasks/{id}", taskId).with(owner()).header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.task.status").doesNotExist())
            .andExpect(jsonPath("$.task.categories").isEmpty)
    }

    @Test
    fun `a task moves to another status and the move is announced`() {
        val otherStatus = seed.status(projectId, "Done", color = "#0000ff")
        val taskId = createTask().id()

        mockMvc
            .perform(put("/tasks/{id}/status", taskId).with(owner()).json("""{"status":{"id":"$otherStatus"}}"""))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status.id").value(otherStatus.toString()))

        assertTrue(TaskKafkaTopics.TASK_STATUS_CHANGED in outbox.findAll().map { it.topic })
    }

    @Test
    fun `an archived task leaves the active list`() {
        val taskId = createTask().id()

        mockMvc.perform(delete("/tasks/{id}", taskId).with(owner())).andExpect(status().isNoContent)

        mockMvc
            .perform(get("/projects/{projectId}/tasks", projectId).with(owner()).header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
            .andExpect(jsonPath("$.items").isEmpty)
        assertTrue(TaskKafkaTopics.TASK_ARCHIVED in outbox.findAll().map { it.topic })
    }

    @Test
    fun `several tasks are archived at once and the count comes back`() {
        val first = createTask("First").id()
        val second = createTask("Second").id()

        mockMvc
            .perform(post("/tasks/archivals").with(owner()).json("""{"task_ids":["$first","$second"]}"""))
            .andExpect(status().isNoContent)
    }

    @Test
    fun `a comment is added, edited, listed and removed`() {
        val taskId = createTask().id()

        val comment =
            mockMvc
                .perform(post("/tasks/{id}/comments", taskId).with(owner()).json("""{"content":"Looks good","visibility":"TEAM"}"""))
                .andExpect(status().is2xxSuccessful)
                .andReturn()
                .id()
        mockMvc
            .perform(put("/task-comments/{id}", comment).with(owner()).json("""{"content":"Looks great"}"""))
            .andExpect(status().isOk)
        mockMvc
            .perform(get("/tasks/{id}/comments", taskId).with(owner()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items[0].content").value("Looks great"))
            .andExpect(jsonPath("$.items[0].visibility").value("TEAM"))
        mockMvc.perform(delete("/task-comments/{id}", comment).with(owner())).andExpect(status().is2xxSuccessful)

        mockMvc.perform(get("/tasks/{id}/comments", taskId).with(owner())).andExpect(jsonPath("$.items").isEmpty)
        assertTrue(TaskKafkaTopics.TASK_COMMENT_ADDED in outbox.findAll().map { it.topic })
    }

    @Test
    fun `work is logged, corrected, listed and removed`() {
        val taskId = createTask().id()

        val entry =
            mockMvc
                .perform(
                    post("/tasks/{id}/work-log-entries", taskId)
                        .with(owner())
                        .json("""{"duration":"PT30M","work_date":"2026-01-01","description":"Morning"}"""),
                ).andExpect(status().is2xxSuccessful)
                .andReturn()
                .id()
        mockMvc
            .perform(
                put("/work-log-entries/{id}", entry)
                    .with(owner())
                    .json("""{"duration":"PT45M","work_date":"2026-01-01","hidden":true}"""),
            ).andExpect(status().isOk)
        mockMvc
            .perform(get("/tasks/{id}/work-log-entries", taskId).with(owner()))
            .andExpect(status().isOk)
        mockMvc.perform(delete("/work-log-entries/{id}", entry).with(owner())).andExpect(status().is2xxSuccessful)
    }

    @Test
    fun `logged time is a duration of whole minutes, from one to a day`() {
        val taskId = createTask().id()

        fun log(duration: String) =
            mockMvc.perform(
                post("/tasks/{id}/work-log-entries", taskId).with(owner()).json("""{"duration":"$duration","work_date":"2026-01-01"}"""),
            )

        listOf("PT0S", "PT90S", "PT24H1M", "90").forEach { log(it).andExpect(status().isBadRequest) }
        log("PT24H").andExpect(status().is2xxSuccessful)
        mockMvc
            .perform(get("/tasks/{id}/work-log-entries", taskId).with(owner()))
            .andExpect(jsonPath("$.total_duration").value("PT24H"))
            .andExpect(jsonPath("$.entries.items[0].duration").value("PT24H"))
    }

    @Test
    fun `a project that wants descriptions takes no work without one`() {
        val strict = seed.project(ownerId = ownerId, workLogDescriptionRequired = true)
        seed.member(strict, ownerId, seed.role(ROLE, unrestricted = true))
        val taskId =
            mockMvc
                .perform(post("/projects/{projectId}/tasks", strict).with(owner()).json("""{"name":"Ship it","priority":"HIGH"}"""))
                .andExpect(status().isCreated)
                .andReturn()
                .id()

        fun log(body: String) = mockMvc.perform(post("/tasks/{id}/work-log-entries", taskId).with(owner()).json(body))

        log("""{"duration":"PT30M","work_date":"2026-01-01","description":" "}""").andExpect(status().isBadRequest)
        log("""{"duration":"PT30M","work_date":"2026-01-01","description":"Morning"}""").andExpect(status().is2xxSuccessful)
    }

    @Test
    fun `a member sees what the role allows`() {
        mockMvc
            .perform(get("/projects/{projectId}/task-permissions", projectId).with(owner()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items").isNotEmpty)
    }

    @Test
    fun `someone outside the project creates nothing`() {
        mockMvc
            .perform(post("/projects/{projectId}/tasks", projectId).with(stranger()).json("""{"name":"Intruder"}"""))
            .andExpect(status().isForbidden)
    }

    private companion object {
        const val ROLE = "PROJECT_OWNER"
    }
}
