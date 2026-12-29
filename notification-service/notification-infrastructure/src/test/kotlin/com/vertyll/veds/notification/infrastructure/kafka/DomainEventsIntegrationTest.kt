package com.vertyll.veds.notification.infrastructure.kafka

import com.vertyll.veds.iam.UserRegisteredEvent
import com.vertyll.veds.notification.domain.model.NotificationType
import com.vertyll.veds.notification.domain.repository.NotificationRepository
import com.vertyll.veds.notification.domain.repository.RecipientDirectoryRepository
import com.vertyll.veds.notification.infrastructure.IntegrationTestBase
import com.vertyll.veds.project.ProjectMemberInvitedEvent
import com.vertyll.veds.project.ProjectMemberJoinedEvent
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.event.Events
import com.vertyll.veds.shared.messaging.kafka.CloudEventHeaders
import com.vertyll.veds.shared.messaging.kafka.persistence.outbox.OutboxRepository
import com.vertyll.veds.task.TaskArchivedEvent
import com.vertyll.veds.task.TaskAssignedEvent
import com.vertyll.veds.task.TaskCreatedEvent
import org.apache.kafka.clients.producer.ProducerRecord
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Test
import org.springframework.kafka.core.KafkaTemplate
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class DomainEventsIntegrationTest(
    private val kafka: KafkaTemplate<String, ByteArray>,
    private val serializer: AvroPayloadSerializer,
    private val notifications: NotificationRepository,
    private val recipients: RecipientDirectoryRepository,
    private val outbox: OutboxRepository,
) : IntegrationTestBase() {
    private val reader = UUID.randomUUID()
    private val actor = UUID.randomUUID()
    private val projectId = UUID.randomUUID()
    private val taskId = UUID.randomUUID()

    private fun publish(
        topic: String,
        event: Any,
        sagaId: String? = null,
        flowId: String? = null,
    ) {
        val eventId = Events.newId()
        val record = ProducerRecord<String, ByteArray>(topic, eventId, serializer.serialize(topic, event))
        record.headers().add(CloudEventHeaders.ID, eventId.toByteArray(StandardCharsets.UTF_8))
        sagaId?.let { record.headers().add(CloudEventHeaders.CORRELATION_ID, it.toByteArray(StandardCharsets.UTF_8)) }
        flowId?.let { record.headers().add(CloudEventHeaders.FLOW_ID, it.toByteArray(StandardCharsets.UTF_8)) }
        kafka.send(record).get()
    }

    private fun typesRaisedFor(recipient: UUID) = notifications.findAllActiveBy(recipient).map { it.type }

    private fun taskAssigned(vararg assignees: UUID) =
        TaskAssignedEvent
            .newBuilder()
            .setTaskId(taskId.toString())
            .setProjectId(projectId.toString())
            .setAssigneeIds(assignees.map { it.toString() })
            .setAssignedBy(actor.toString())
            .setVersion(0)
            .build()

    private fun taskCreated(vararg assignees: UUID) =
        TaskCreatedEvent
            .newBuilder()
            .setTaskId(taskId.toString())
            .setProjectId(projectId.toString())
            .setName("Ship it")
            .setCreatedBy(actor.toString())
            .setAssigneeIds(assignees.map { it.toString() })
            .setVersion(0)
            .build()

    @Test
    fun `an assignee hears of a new task and of being assigned`() {
        publish(NotificationKafkaTopics.Consumed.TASK_CREATED, taskCreated(reader))
        publish(NotificationKafkaTopics.Consumed.TASK_ASSIGNED, taskAssigned(reader))

        await().atMost(TIMEOUT).until { typesRaisedFor(reader).size == 2 }
        assertEquals(
            setOf(NotificationType.TASK_CREATED, NotificationType.TASK_ASSIGNED),
            typesRaisedFor(reader).toSet(),
        )
    }

    @Test
    fun `whoever assigned the task is not told about it`() {
        publish(NotificationKafkaTopics.Consumed.TASK_ASSIGNED, taskAssigned(actor, reader))

        await().atMost(TIMEOUT).until { typesRaisedFor(reader).isNotEmpty() }
        assertEquals(emptyList(), typesRaisedFor(actor))
    }

    @Test
    fun `a new member is welcomed`() {
        publish(
            NotificationKafkaTopics.Consumed.PROJECT_MEMBER_JOINED,
            ProjectMemberJoinedEvent
                .newBuilder()
                .setProjectId(projectId.toString())
                .setMemberId(UUID.randomUUID().toString())
                .setUserId(reader.toString())
                .setRoleCode("MEMBER")
                .setVersion(0)
                .build(),
        )

        await().atMost(TIMEOUT).until { typesRaisedFor(reader) == listOf(NotificationType.PROJECT_MEMBER_JOINED) }
    }

    @Test
    fun `an invitation to someone without an account goes out by mail, under the flow id of the request`() {
        val sagaId = "saga-${UUID.randomUUID()}"
        val flowId = "flow-${UUID.randomUUID()}"

        publish(
            NotificationKafkaTopics.Consumed.PROJECT_MEMBER_INVITED,
            ProjectMemberInvitedEvent
                .newBuilder()
                .setProjectId(projectId.toString())
                .setProjectName("Apollo")
                .setInvitationId(UUID.randomUUID().toString())
                .setInviteeEmail("guest@example.com")
                .setInviterId(actor.toString())
                .setVersion(0)
                .build(),
            sagaId,
            flowId,
        )

        await().atMost(TIMEOUT).until {
            outbox.findAll().any {
                it.topic == NotificationKafkaTopics.MAIL_REQUESTED && it.sagaId == sagaId && it.flowId == flowId
            }
        }
    }

    @Test
    fun `an archived task takes its notifications with it`() {
        publish(NotificationKafkaTopics.Consumed.TASK_ASSIGNED, taskAssigned(reader))
        await().atMost(TIMEOUT).until { typesRaisedFor(reader).isNotEmpty() }

        publish(
            NotificationKafkaTopics.Consumed.TASK_ARCHIVED,
            TaskArchivedEvent
                .newBuilder()
                .setTaskId(taskId.toString())
                .setProjectId(projectId.toString())
                .setVersion(0)
                .build(),
        )

        await().atMost(TIMEOUT).until { typesRaisedFor(reader).isEmpty() }
    }

    private fun registered(
        email: String,
        version: Long,
    ) = UserRegisteredEvent
        .newBuilder()
        .setUserId(reader.toString())
        .setEmail(email)
        .setFirstName("Ada")
        .setLastName("Lovelace")
        .setVersion(version)
        .build()

    @Test
    fun `a registered user becomes a known recipient`() {
        publish(USER_REGISTERED, registered("reader@example.com", version = 0))

        await().atMost(TIMEOUT).until { recipients.findById(reader) != null }
        assertTrue(recipients.findByEmail("reader@example.com") != null)
    }

    /** The two topics of a user have no order between them, so only the version says which state is newer. */
    @Test
    fun `an older state of a user that arrives late changes nothing`() {
        publish(USER_REGISTERED, registered("newer@example.com", version = 5))
        await().atMost(TIMEOUT).until { recipients.findById(reader) != null }

        publish(USER_REGISTERED, registered("older@example.com", version = 4))
        publish(USER_REGISTERED, registered("newest@example.com", version = 6))
        await().atMost(TIMEOUT).until { recipients.findById(reader)?.version == 6L }

        assertEquals("newest@example.com", recipients.findById(reader)?.email)
    }

    private companion object {
        const val USER_REGISTERED = "user-registered"
        val TIMEOUT: Duration = Duration.ofSeconds(30)
    }
}
