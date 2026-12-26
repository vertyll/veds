package com.vertyll.veds.projectmanagement.project.infrastructure.kafka.producer

import com.vertyll.veds.project.ProjectMemberInvitedEvent
import com.vertyll.veds.project.ProjectMemberJoinedEvent
import com.vertyll.veds.projectmanagement.project.application.port.outbound.ProjectEventPublisherPort
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectInvitation
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectMember
import com.vertyll.veds.projectmanagement.project.infrastructure.kafka.ProjectEventTypes
import com.vertyll.veds.projectmanagement.project.infrastructure.kafka.ProjectKafkaTopics
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.kafka.KafkaOutboxProcessor
import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class KafkaProjectEventPublisherAdapter(
    private val kafkaOutboxProcessor: KafkaOutboxProcessor,
    private val avroPayloadSerializer: AvroPayloadSerializer,
) : ProjectEventPublisherPort {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun publishMemberInvited(
        invitation: ProjectInvitation,
        projectName: String,
        sagaId: String?,
    ) {
        val event =
            ProjectMemberInvitedEvent
                .newBuilder()
                .setProjectId(invitation.projectId.toString())
                .setProjectName(projectName)
                .setInvitationId(invitation.id.toString())
                .setInviteeEmail(invitation.inviteeEmail)
                .setInviterId(invitation.inviterId.toString())
                .setVersion(invitation.storedVersion())
                .build()
        enqueue(
            topic = ProjectKafkaTopics.PROJECT_MEMBER_INVITED,
            type = ProjectEventTypes.PROJECT_MEMBER_INVITED,
            subject = invitation.id,
            event = event,
            sagaId = sagaId,
        )
    }

    override fun publishMemberJoined(
        member: ProjectMember,
        roleCode: String,
    ) {
        val event =
            ProjectMemberJoinedEvent
                .newBuilder()
                .setProjectId(member.projectId.toString())
                .setMemberId(member.id.toString())
                .setUserId(member.userId.toString())
                .setRoleCode(roleCode)
                .setVersion(member.storedVersion())
                .build()
        enqueue(
            topic = ProjectKafkaTopics.PROJECT_MEMBER_JOINED,
            type = ProjectEventTypes.PROJECT_MEMBER_JOINED,
            subject = member.id,
            event = event,
        )
    }

    private fun enqueue(
        topic: String,
        type: String,
        subject: UUID,
        event: Any,
        sagaId: String? = null,
    ) {
        val payload = avroPayloadSerializer.serialize(topic, event)
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = topic,
            key = subject.toString(),
            payload = payload,
            context = MessageContext(type = type, subject = subject.toString(), sagaId = sagaId),
        )
        logger.debug("Saved {} to outbox for {} (sagaId: {})", topic, subject, sagaId)
    }
}

private fun ProjectInvitation.storedVersion(): Long = checkNotNull(version) { ALREADY_STORED }

private fun ProjectMember.storedVersion(): Long = checkNotNull(version) { ALREADY_STORED }

// The version orders the events about one aggregate, so it is the one the change was stored with.
private const val ALREADY_STORED = "an event is published about what is already stored"
