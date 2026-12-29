package com.vertyll.veds.iam.infrastructure.kafka.producer

import com.vertyll.veds.iam.UserProfileUpdatedEvent
import com.vertyll.veds.iam.UserRegisteredEvent
import com.vertyll.veds.iam.application.port.outbound.AuthEventPublisherPort
import com.vertyll.veds.iam.domain.model.User
import com.vertyll.veds.iam.infrastructure.kafka.IamEventTypes
import com.vertyll.veds.iam.infrastructure.kafka.IamKafkaTopics
import com.vertyll.veds.mail.mail.MailRequestedCommand
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.event.Events
import com.vertyll.veds.shared.messaging.kafka.KafkaOutboxProcessor
import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class KafkaAuthEventPublisherAdapter(
    private val kafkaOutboxProcessor: KafkaOutboxProcessor,
    private val avroPayloadSerializer: AvroPayloadSerializer,
) : AuthEventPublisherPort {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun requestMail(
        to: String,
        templateName: String,
        variables: Map<String, String>,
        replyTo: String?,
        priority: Int,
        sagaId: String?,
    ) {
        val eventId = Events.newId()
        val event =
            MailRequestedCommand
                .newBuilder()
                .setTo(to)
                .setTemplateName(templateName)
                .setVariables(variables)
                .setReplyTo(replyTo)
                .setPriority(priority)
                .build()
        val payload = avroPayloadSerializer.serialize(IamKafkaTopics.MAIL_REQUESTED, event)
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = IamKafkaTopics.MAIL_REQUESTED,
            key = eventId,
            payload = payload,
            context =
                MessageContext(
                    type = IamEventTypes.MAIL_REQUESTED,
                    subject = eventId,
                    sagaId = sagaId,
                    eventId = eventId,
                ),
        )
        logger.info("Saved {} mail request to outbox (sagaId: {})", templateName, sagaId)
        logger.debug("Recipient of the {} mail request: {}", templateName, to)
    }

    override fun publishUserRegistered(user: User) {
        val event =
            UserRegisteredEvent
                .newBuilder()
                .setUserId(accountOf(user).toString())
                .setEmail(user.email)
                .setFirstName(user.firstName)
                .setLastName(user.lastName)
                .setVersion(user.storedVersion())
                .build()
        enqueueUserEvent(
            topic = IamKafkaTopics.USER_REGISTERED,
            type = IamEventTypes.USER_REGISTERED,
            userId = accountOf(user),
            event = event,
        )
    }

    override fun publishUserProfileUpdated(user: User) {
        val event =
            UserProfileUpdatedEvent
                .newBuilder()
                .setUserId(accountOf(user).toString())
                .setEmail(user.email)
                .setFirstName(user.firstName)
                .setLastName(user.lastName)
                .setAvatarFileId(user.avatarFileId?.toString())
                .setVersion(user.storedVersion())
                .build()
        enqueueUserEvent(
            topic = IamKafkaTopics.USER_PROFILE_UPDATED,
            type = IamEventTypes.USER_PROFILE_UPDATED,
            userId = accountOf(user),
            event = event,
        )
    }

    private fun enqueueUserEvent(
        topic: String,
        type: String,
        userId: UUID,
        event: Any,
    ) {
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = topic,
            key = userId.toString(),
            payload = avroPayloadSerializer.serialize(topic, event),
            context = MessageContext(type = type, subject = userId.toString()),
        )
        logger.debug("Saved {} to outbox for user {}", topic, userId)
    }
}

private fun User.storedVersion(): Long = checkNotNull(version) { ALREADY_STORED }

// The version orders the events about one aggregate, so it is the one the change was stored with.
internal const val ALREADY_STORED = "an event is published about what is already stored"

private fun accountOf(user: User): UUID = checkNotNull(user.keycloakId) { "only a user with an account is announced" }
