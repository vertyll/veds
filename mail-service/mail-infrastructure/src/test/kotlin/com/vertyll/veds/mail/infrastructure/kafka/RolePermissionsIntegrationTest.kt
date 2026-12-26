package com.vertyll.veds.mail.infrastructure.kafka

import com.vertyll.veds.iam.RolePermissionsChangedEvent
import com.vertyll.veds.iam.RoleScope
import com.vertyll.veds.mail.infrastructure.IntegrationTestBase
import com.vertyll.veds.mail.infrastructure.persistence.repository.RolePermissionsJpaRepository
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.event.Events
import com.vertyll.veds.shared.messaging.kafka.CloudEventHeaders
import com.vertyll.veds.sharedauthz.PermissionCatalogue
import com.vertyll.veds.sharedauthz.RolePermissionsSource
import org.apache.kafka.clients.producer.ProducerRecord
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Test
import org.springframework.data.repository.findByIdOrNull
import org.springframework.kafka.core.KafkaTemplate
import java.nio.charset.StandardCharsets
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse

internal class RolePermissionsIntegrationTest(
    private val kafka: KafkaTemplate<String, ByteArray>,
    private val serializer: AvroPayloadSerializer,
    private val roles: RolePermissionsJpaRepository,
    private val source: RolePermissionsSource,
    private val catalogue: PermissionCatalogue,
) : IntegrationTestBase() {
    private fun change(
        role: String,
        scope: RoleScope = RoleScope.GLOBAL,
        removed: Boolean = false,
        permissions: List<String> = emptyList(),
        generation: Long = 1,
        version: Long = 0,
    ) {
        val eventId = Events.newId()
        val event =
            RolePermissionsChangedEvent
                .newBuilder()
                .setRole(role)
                .setScope(scope)
                .setRemoved(removed)
                .setUnrestricted(false)
                .setPermissions(permissions)
                .setGeneration(generation)
                .setVersion(version)
                .build()
        val record = ProducerRecord<String, ByteArray>(TOPIC, eventId, serializer.serialize(TOPIC, event))
        record.headers().add(CloudEventHeaders.ID, eventId.toByteArray(StandardCharsets.UTF_8))
        kafka.send(record).get()
    }

    @Test
    fun `a role keeps only the permissions this service knows`() {
        val known = catalogue.names.first()

        change("EDITOR", permissions = listOf(known, "SOMEONE_ELSES_PERMISSION"))

        await().atMost(TIMEOUT).until { roles.existsById("EDITOR") }
        assertEquals(setOf(known), source.forRoles(listOf("EDITOR")))
        assertFalse(source.isUnrestricted(listOf("EDITOR")))
    }

    @Test
    fun `a removed role grants nothing any more`() {
        change("TEMPORARY", permissions = listOf(catalogue.names.first()))
        await().atMost(TIMEOUT).until { roles.existsById("TEMPORARY") }

        change("TEMPORARY", removed = true, version = 1)

        await().atMost(TIMEOUT).until { roles.findByIdOrNull("TEMPORARY")?.version == 1L }
        assertEquals(emptySet(), source.forRoles(listOf("TEMPORARY")))
    }

    @Test
    fun `an older version that arrives late does not bring a removed role back`() {
        val known = catalogue.names.first()
        change("RETIRED", removed = true, version = 3)
        change("RETIRED", permissions = listOf(known), version = 2)
        change("AFTER_THE_RETIRED_ROLE", permissions = listOf(known))
        await().atMost(TIMEOUT).until { roles.existsById("AFTER_THE_RETIRED_ROLE") }

        assertEquals(emptySet(), source.forRoles(listOf("RETIRED")))
    }

    @Test
    fun `a role created anew under a removed name counts from the start`() {
        val known = catalogue.names.first()
        change("REVIVED", removed = true, version = 3)
        change("REVIVED", permissions = listOf(known), generation = 2)

        await().atMost(TIMEOUT).until { source.forRoles(listOf("REVIVED")) == setOf(known) }
    }

    @Test
    fun `a project role is ignored, as mail belongs to no project`() {
        change("PROJECT_VIEWER", scope = RoleScope.PROJECT, permissions = listOf(catalogue.names.first()))
        change("AFTER_THE_PROJECT_ROLE", permissions = listOf(catalogue.names.first()))

        await().atMost(TIMEOUT).until { roles.existsById("AFTER_THE_PROJECT_ROLE") }
        assertFalse(roles.existsById("PROJECT_VIEWER"))
    }

    private companion object {
        const val TOPIC = "role-permissions-changed"
        val TIMEOUT: Duration = Duration.ofSeconds(30)
    }
}
