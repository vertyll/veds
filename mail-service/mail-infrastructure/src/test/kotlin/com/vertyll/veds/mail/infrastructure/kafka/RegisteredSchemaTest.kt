package com.vertyll.veds.mail.infrastructure.kafka

import com.vertyll.veds.mail.mail.MailRequestedCommand
import com.vertyll.veds.shared.messaging.avro.AvroPayloadDeserializer
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import io.confluent.kafka.schemaregistry.avro.AvroSchema
import io.confluent.kafka.schemaregistry.testutil.MockSchemaRegistry
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.assertEquals

/**
 * In production a service registers nothing, so the schema of a generated class must be found among
 * those the provisioner registered from the files in `contracts/`.
 */
class RegisteredSchemaTest {
    private val production =
        ApplicationContextRunner()
            .withUserConfiguration(Class.forName("com.vertyll.veds.shared.messaging.avro.AvroSerDeAutoConfiguration"))
            .withPropertyValues(
                "spring.kafka.bootstrap-servers=broker:9092",
                "spring.kafka.properties.schema.registry.url=mock://$SCOPE",
                "spring.kafka.properties.auto.register.schemas=false",
                "spring.kafka.security.protocol=PLAINTEXT",
                "spring.kafka.ssl.trust-store-location=",
                "spring.kafka.ssl.trust-store-type=PKCS12",
                "spring.kafka.ssl.trust-store-password=",
                "spring.kafka.consumer.group-id=group",
                "spring.kafka.consumer.auto-offset-reset=earliest",
            )

    @Test
    fun `a generated class is written with the schema registered from its contract`() {
        val contract = Path.of("../../contracts/mail-service/mail-requested/v1/mail-requested.avsc").readText()
        MockSchemaRegistry.getClientForScope(SCOPE).register("$TOPIC-value", AvroSchema(contract))
        val command =
            MailRequestedCommand
                .newBuilder()
                .setTo("reader@example.com")
                .setTemplateName("WELCOME")
                .setVariables(mapOf("name" to "Ada"))
                .setReplyTo(null)
                .setPriority(0)
                .build()

        production.run { context ->
            val payload = context.getBean(AvroPayloadSerializer::class.java).serialize(TOPIC, command)

            assertEquals(command, context.getBean(AvroPayloadDeserializer::class.java).deserialize(TOPIC, payload))
        }
    }

    private companion object {
        const val SCOPE = "registered-contracts"
        const val TOPIC = "mail-requested"
    }
}
