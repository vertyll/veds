package com.vertyll.veds.notification.infrastructure.web

import com.jayway.jsonpath.JsonPath
import com.vertyll.veds.notification.domain.model.Notification
import com.vertyll.veds.notification.domain.model.NotificationType
import com.vertyll.veds.notification.domain.repository.NotificationRepository
import com.vertyll.veds.notification.infrastructure.IntegrationTestBase
import org.junit.jupiter.api.Test
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.net.URI
import java.util.UUID
import kotlin.test.assertEquals

@AutoConfigureMockMvc
internal class NotificationInboxIntegrationTest(
    private val mockMvc: MockMvc,
    private val notifications: NotificationRepository,
) : IntegrationTestBase() {
    private fun caller(id: UUID) = jwt().jwt { it.subject(id.toString()) }

    @Test
    fun `the health endpoint is open and the inbox needs a token`() {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk)

        mockMvc.perform(get("/notifications").header("Prefer", "return=total-count")).andExpect(status().isUnauthorized)
    }

    @Test
    fun `the inbox lists only the caller's own notifications`() {
        val reader = UUID.randomUUID()
        val own = notifications.save(Notification.create(reader, NotificationType.TASK_ASSIGNED))
        notifications.save(Notification.create(UUID.randomUUID(), NotificationType.TASK_ASSIGNED))

        mockMvc
            .perform(get("/notifications").header("Prefer", "return=total-count").with(caller(reader)))
            .andExpect(status().isOk)
            .andExpect(header().string("Preference-Applied", "return=total-count"))
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.items[0].id").value(own.id.toString()))
    }

    @Test
    fun `the inbox narrows to the project and the type asked for`() {
        val reader = UUID.randomUUID()
        val project = UUID.randomUUID()
        val wanted = notifications.save(Notification.create(reader, NotificationType.TASK_CREATED, projectId = project))
        notifications.save(Notification.create(reader, NotificationType.TASK_ASSIGNED, projectId = project))
        notifications.save(Notification.create(reader, NotificationType.TASK_CREATED))

        mockMvc
            .perform(
                get("/notifications")
                    .header("Prefer", "return=total-count")
                    .param("project_id", project.toString())
                    .param("type", NotificationType.TASK_CREATED.name)
                    .with(caller(reader)),
            ).andExpect(status().isOk)
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.items[0].id").value(wanted.id.toString()))
    }

    @Test
    fun `the inbox leaves out what was read when only unread ones are asked for`() {
        val reader = UUID.randomUUID()
        val unread = notifications.save(Notification.create(reader, NotificationType.TASK_CREATED))
        notifications.save(Notification.create(reader, NotificationType.TASK_ASSIGNED).markRead())

        mockMvc
            .perform(get("/notifications").header("Prefer", "return=total-count").param("only_unread", "true").with(caller(reader)))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.items[0].id").value(unread.id.toString()))
    }

    @Test
    fun `a token whose subject is no identifier is refused, naming the claim`() {
        mockMvc
            .perform(get("/notifications").header("Prefer", "return=total-count").with(jwt().jwt { it.subject("not-a-uuid") }))
            .andExpect(status().isForbidden)
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
    }

    @Test
    fun `the older notifications are reached by the links, once each`() {
        val reader = UUID.randomUUID()
        val saved = List(5) { notifications.save(Notification.create(reader, NotificationType.TASK_CREATED)).id.toString() }

        val read =
            generateSequence("/notifications?limit=2" to emptyList<String>()) { (link, _) ->
                link.takeIf { it.isNotEmpty() }?.let { followed(it, reader) }
            }.flatMap { (_, ids) -> ids }.toList()

        assertEquals(5, read.size)
        assertEquals(saved.toSet(), read.toSet())
    }

    private fun followed(
        link: String,
        reader: UUID,
    ): Pair<String, List<String>> {
        val page =
            mockMvc
                .perform(get(URI(link)).with(caller(reader)))
                .andExpect(status().isOk)
                .andReturn()
                .response.contentAsString
        val next = JsonPath.read<List<String>>(page, "$[?(@.next)].next").firstOrNull().orEmpty()
        return next.removePrefix("https://api.veds.test") to JsonPath.read(page, "$.items[*].id")
    }
}
