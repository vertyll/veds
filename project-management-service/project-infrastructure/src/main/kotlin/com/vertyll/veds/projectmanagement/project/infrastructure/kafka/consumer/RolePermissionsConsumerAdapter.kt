package com.vertyll.veds.projectmanagement.project.infrastructure.kafka.consumer

import com.vertyll.veds.iam.RolePermissionsChangedEvent
import com.vertyll.veds.iam.RoleScope
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectRole
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectRoleCode
import com.vertyll.veds.projectmanagement.project.domain.model.RoleRevision
import com.vertyll.veds.projectmanagement.project.domain.model.Translation
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRoleRepository
import com.vertyll.veds.projectmanagement.project.infrastructure.kafka.ProjectKafkaTopics
import com.vertyll.veds.shared.messaging.avro.AvroPayloadDeserializer
import com.vertyll.veds.shared.messaging.kafka.CloudEventHeaders
import com.vertyll.veds.shared.messaging.kafka.ProcessedEventGuard
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.messaging.handler.annotation.Header
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
internal class RolePermissionsConsumerAdapter(
    private val avroPayloadDeserializer: AvroPayloadDeserializer,
    private val roleRepository: ProjectRoleRepository,
    private val processedEventGuard: ProcessedEventGuard,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @KafkaListener(topics = [ProjectKafkaTopics.Consumed.ROLE_PERMISSIONS_CHANGED])
    @Transactional
    fun onRolePermissionsChanged(
        @Payload payload: ByteArray,
        @Header(CloudEventHeaders.ID) eventId: String,
    ) {
        val topic = ProjectKafkaTopics.Consumed.ROLE_PERMISSIONS_CHANGED
        if (!processedEventGuard.claim(eventId, GROUP_PREFIX + topic)) {
            logger.debug("Already handled {} from {}", eventId, topic)
            return
        }

        val event = avroPayloadDeserializer.deserialize(topic, payload) as RolePermissionsChangedEvent

        if (event.scope != RoleScope.PROJECT) {
            logger.debug("Ignoring {} role {}: only a project role can be held in a project", event.scope, event.role)
            return
        }

        val code = ProjectRoleCode(event.role.toString())
        val known =
            roleRepository.findByCode(code)
                ?: ProjectRole.create(code = code, permissions = emptySet(), translations = setOf(defaultTranslation(code)))
        val announced =
            known.announcedAs(
                announced = RoleRevision(generation = event.generation, version = event.version),
                permissions = event.permissions.mapTo(mutableSetOf()) { it.toString() },
                unrestricted = event.unrestricted,
                isActive = !event.removed,
            )
        if (announced === known) {
            logger.info("Skipping version {} of role {}: a newer one is already known", event.version, code)
            return
        }

        roleRepository.save(announced)
    }

    private fun defaultTranslation(code: ProjectRoleCode) = Translation(language = LanguageTag.of("en"), name = code.value)

    private companion object {
        const val GROUP_PREFIX = "project-management-service:"
    }
}
