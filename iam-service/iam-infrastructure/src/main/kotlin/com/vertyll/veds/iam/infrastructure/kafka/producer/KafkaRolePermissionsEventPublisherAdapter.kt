package com.vertyll.veds.iam.infrastructure.kafka.producer

import com.vertyll.veds.iam.RolePermissionsChangedEvent
import com.vertyll.veds.iam.application.port.outbound.RolePermissionsEventPublisherPort
import com.vertyll.veds.iam.domain.model.Role
import com.vertyll.veds.iam.domain.model.RoleScope
import com.vertyll.veds.iam.infrastructure.kafka.IamEventTypes
import com.vertyll.veds.iam.infrastructure.kafka.IamKafkaTopics
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.kafka.KafkaOutboxProcessor
import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import com.vertyll.veds.iam.RoleScope as EventRoleScope

@Component
internal class KafkaRolePermissionsEventPublisherAdapter(
    private val kafkaOutboxProcessor: KafkaOutboxProcessor,
    private val avroPayloadSerializer: AvroPayloadSerializer,
) : RolePermissionsEventPublisherPort {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun publishChanged(role: Role) {
        enqueue(role, version = storedVersionOf(role))
    }

    /** A removal is a change too, so its version follows the last one the role was stored with. */
    override fun publishRemoved(role: Role) {
        enqueue(
            role = role.copy(unrestricted = false, permissions = emptySet()),
            version = storedVersionOf(role) + 1,
            removed = true,
        )
    }

    private fun enqueue(
        role: Role,
        version: Long,
        removed: Boolean = false,
    ) {
        val event =
            RolePermissionsChangedEvent
                .newBuilder()
                .setRole(role.name)
                .setGeneration(checkNotNull(role.id) { "an event is published about what is already stored" })
                .setScope(role.scope.toEventScope())
                .setRemoved(removed)
                .setUnrestricted(role.unrestricted)
                .setPermissions(role.permissions.sorted())
                .setVersion(version)
                .build()
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = IamKafkaTopics.ROLE_PERMISSIONS_CHANGED,
            key = role.name,
            payload = avroPayloadSerializer.serialize(IamKafkaTopics.ROLE_PERMISSIONS_CHANGED, event),
            context = MessageContext(type = IamEventTypes.ROLE_PERMISSIONS_CHANGED, subject = role.name),
        )
        logger.info("Saved role permissions for {} to outbox ({} permissions)", role.name, role.permissions.size)
    }

    private fun storedVersionOf(role: Role): Long = checkNotNull(role.version) { "an event is published about what is already stored" }

    private fun RoleScope.toEventScope(): EventRoleScope =
        when (this) {
            RoleScope.GLOBAL -> EventRoleScope.GLOBAL
            RoleScope.PROJECT -> EventRoleScope.PROJECT
        }
}
