package com.vertyll.veds.projectmanagement.project.infrastructure.kafka.consumer

import com.vertyll.veds.iam.UserProfileUpdatedEvent
import com.vertyll.veds.iam.UserRegisteredEvent
import com.vertyll.veds.projectmanagement.project.domain.model.UserRef
import com.vertyll.veds.projectmanagement.project.domain.repository.UserDirectoryRepository
import com.vertyll.veds.shared.messaging.avro.AvroPayloadDeserializer
import com.vertyll.veds.shared.messaging.kafka.CloudEventHeaders
import com.vertyll.veds.shared.messaging.kafka.ProcessedEventGuard
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.messaging.handler.annotation.Header
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Component
internal class UserProjectionConsumerAdapter(
    private val avroPayloadDeserializer: AvroPayloadDeserializer,
    private val directory: UserDirectoryRepository,
    private val processedEventGuard: ProcessedEventGuard,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @KafkaListener(topics = [USER_REGISTERED])
    @Transactional
    fun onUserRegistered(
        @Payload payload: ByteArray,
        @Header(CloudEventHeaders.ID) eventId: String,
    ) = consume(eventId, USER_REGISTERED) {
        val event = avroPayloadDeserializer.deserialize(USER_REGISTERED, payload) as UserRegisteredEvent
        directory.save(
            UserRef(
                userId = UUID.fromString(event.userId),
                email = event.email,
                firstName = event.firstName,
                lastName = event.lastName,
                version = event.version,
            ),
        )
    }

    @KafkaListener(topics = [USER_PROFILE_UPDATED])
    @Transactional
    fun onUserProfileUpdated(
        @Payload payload: ByteArray,
        @Header(CloudEventHeaders.ID) eventId: String,
    ) = consume(eventId, USER_PROFILE_UPDATED) {
        val event =
            avroPayloadDeserializer.deserialize(USER_PROFILE_UPDATED, payload) as UserProfileUpdatedEvent
        directory.save(
            UserRef(
                userId = UUID.fromString(event.userId),
                email = event.email,
                firstName = event.firstName,
                lastName = event.lastName,
                avatarFileId = event.avatarFileId?.let(UUID::fromString),
                version = event.version,
            ),
        )
    }

    private fun consume(
        eventId: String,
        topic: String,
        block: () -> Unit,
    ) {
        val group = "$GROUP_PREFIX$topic"
        if (!processedEventGuard.claim(eventId, group)) {
            logger.info("Skipping duplicate event {} for {}", eventId, group)
            return
        }
        try {
            block()
        } catch (e: Exception) {
            logger.error("Failed to project {}: {} - will be retried / sent to DLT", topic, e.message, e)
            throw e
        }
    }

    private companion object {
        const val USER_REGISTERED = "user-registered"
        const val USER_PROFILE_UPDATED = "user-profile-updated"
        const val GROUP_PREFIX = "project-management-service:"
    }
}
