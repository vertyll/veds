package com.vertyll.veds.shared.messaging.avro

import com.vertyll.veds.shared.messaging.kafka.KafkaInfraProperties
import org.apache.avro.util.ClassSecurityValidator
import org.apache.kafka.common.errors.SerializationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AvroPayloadRoundTripTest {
    private val properties = properties(registry = "mock://avro-round-trip", autoRegister = true)
    private val configuration = AvroSerDeAutoConfiguration()

    private fun properties(
        registry: String,
        autoRegister: Boolean,
    ) = KafkaInfraProperties(
        bootstrapServers = "broker:9092",
        properties =
            mapOf(
                "schema.registry.url" to registry,
                "auto.register.schemas" to autoRegister.toString(),
                "use.latest.version" to (!autoRegister).toString(),
            ),
        security = KafkaInfraProperties.Security("PLAINTEXT"),
        ssl = KafkaInfraProperties.Ssl("", "PKCS12", ""),
        consumer = KafkaInfraProperties.Consumer("group", "earliest"),
    )

    @Test
    fun `what is serialized for a topic reads back the same`() {
        val payload = configuration.avroPayloadSerializer(properties).serialize("orders", "placed")

        val read = configuration.avroPayloadDeserializer(properties).deserialize("orders", payload)

        assertEquals("placed", read.toString())
    }

    @Test
    fun `without registration a schema the registry does not hold is refused, and a registered one is used`() {
        val production = properties(registry = "mock://avro-registered-only", autoRegister = false)

        assertFailsWith<SerializationException> {
            configuration.avroPayloadSerializer(production).serialize("orders", "placed")
        }

        val pipeline = properties(registry = "mock://avro-registered-only", autoRegister = true)
        configuration.avroPayloadSerializer(pipeline).serialize("orders", "registered")
        val payload = configuration.avroPayloadSerializer(production).serialize("orders", "placed")

        assertEquals("placed", configuration.avroPayloadDeserializer(production).deserialize("orders", payload).toString())
    }

    @Test
    fun `the project's own event classes are trusted and strangers are not`() {
        ClassSecurityValidator.validate(AvroPayloadRoundTripTest::class.java)

        assertFailsWith<SecurityException> { ClassSecurityValidator.validate(Runtime::class.java) }
    }
}
