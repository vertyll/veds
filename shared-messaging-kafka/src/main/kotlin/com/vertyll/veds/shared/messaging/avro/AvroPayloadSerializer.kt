package com.vertyll.veds.shared.messaging.avro

import com.vertyll.veds.shared.messaging.kafka.KafkaInfraProperties
import io.confluent.kafka.serializers.AbstractKafkaSchemaSerDeConfig
import io.confluent.kafka.serializers.KafkaAvroSerializer
import io.confluent.kafka.serializers.KafkaAvroSerializerConfig
import org.apache.kafka.common.serialization.ByteArraySerializer
import org.springframework.kafka.core.KafkaTemplate

/**
 * Thin Kotlin wrapper around Confluent's [KafkaAvroSerializer] configured
 * with the Schema Registry URL and the registration settings taken from
 * [KafkaInfraProperties]: in production it registers nothing and writes with
 * the schema the contracts' pipeline registered.
 *
 * Serializes any Avro `SpecificRecord` / `GenericRecord` value to the
 * Confluent wire format (`[magic byte][schema-id][avro payload]`) so that
 * the resulting [ByteArray] can be handed to the standard
 * [ByteArraySerializer]-based [KafkaTemplate] used by the outbox
 * processor. Paired with [AvroPayloadDeserializer] on the consumer side.
 */
class AvroPayloadSerializer(
    properties: KafkaInfraProperties,
) {
    private val serializer =
        KafkaAvroSerializer().apply {
            configure(
                mapOf(
                    AbstractKafkaSchemaSerDeConfig.SCHEMA_REGISTRY_URL_CONFIG to properties.schemaRegistryUrl,
                    AbstractKafkaSchemaSerDeConfig.AUTO_REGISTER_SCHEMAS to properties.autoRegisterSchemas,
                    // The schema the class was generated from, never a newer one its fields would not match.
                    AbstractKafkaSchemaSerDeConfig.USE_LATEST_VERSION to false,
                    // The generated classes mark their strings as Java ones, which the registered schema does not.
                    KafkaAvroSerializerConfig.AVRO_REMOVE_JAVA_PROPS_CONFIG to true,
                ),
                false,
            )
        }

    /**
     * Serializes [value] for the given [topic] and returns the Confluent
     * Avro wire-format bytes. A schema the registry does not hold fails here
     * unless registration is on, as it is only locally and in tests. [value]
     * must be an Avro `SpecificRecord` or `GenericRecord`.
     */
    fun serialize(
        topic: String,
        value: Any,
    ): ByteArray = serializer.serialize(topic, value)
}
