package com.vertyll.veds.translation.infrastructure.kafka

import com.vertyll.veds.iam.RolePermissionsChangedEvent
import com.vertyll.veds.iam.RoleScope
import com.vertyll.veds.shared.messaging.avro.AvroPayloadDeserializer
import com.vertyll.veds.shared.messaging.kafka.CloudEventHeaders
import com.vertyll.veds.shared.messaging.kafka.ProcessedEventGuard
import com.vertyll.veds.sharedauthz.PermissionCatalogue
import com.vertyll.veds.translation.infrastructure.persistence.entity.RolePermissionsJpaEntity
import com.vertyll.veds.translation.infrastructure.persistence.repository.RolePermissionsJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.messaging.handler.annotation.Header
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Component
internal class RolePermissionsConsumerAdapter(
    private val avroPayloadDeserializer: AvroPayloadDeserializer,
    private val repository: RolePermissionsJpaRepository,
    private val catalogue: PermissionCatalogue,
    private val processedEventGuard: ProcessedEventGuard,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @KafkaListener(topics = [TOPIC])
    @Transactional
    fun onRolePermissionsChanged(
        @Payload payload: ByteArray,
        @Header(CloudEventHeaders.ID) eventId: String,
    ) {
        if (!processedEventGuard.claim(eventId, GROUP_PREFIX + TOPIC)) {
            logger.debug("Already handled {} from {}", eventId, TOPIC)
            return
        }

        val event = avroPayloadDeserializer.deserialize(TOPIC, payload) as RolePermissionsChangedEvent
        val role = event.role.toString()

        if (event.scope != RoleScope.GLOBAL) {
            logger.debug("Ignoring {} role {}: the catalogue is administered platform-wide", event.scope, role)
            return
        }

        val entity = repository.findForUpdate(role) ?: RolePermissionsJpaEntity(roleName = role)
        if (entity.isNewerThan(generation = event.generation, version = event.version)) {
            logger.info("Skipping version {} of role {}: a newer one is already known", event.version, role)
            return
        }

        // A removed role comes with no permissions, and its row stays to say how far this service has got.
        entity.permissions =
            event.permissions
                .mapTo(mutableSetOf()) { it.toString() }
                .intersect(catalogue.names)
                .toMutableSet()
        entity.unrestricted = event.unrestricted
        entity.generation = event.generation
        entity.version = event.version
        entity.updatedAt = Instant.now()
        repository.save(entity)
    }

    private companion object {
        const val TOPIC = "role-permissions-changed"
        const val GROUP_PREFIX = "translation-service:"
    }
}
