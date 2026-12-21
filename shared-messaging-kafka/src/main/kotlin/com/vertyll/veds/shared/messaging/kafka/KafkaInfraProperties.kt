package com.vertyll.veds.shared.messaging.kafka

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

/**
 * Type-safe configuration for the shared Kafka infrastructure.
 *
 * Bound from `spring.kafka.*` in `application.yml`, mirroring the keys used by Spring Boot's
 * own Kafka configuration so existing `application-*.yml` files remain compatible.
 */
@ConfigurationProperties(prefix = "spring.kafka")
@Validated
data class KafkaInfraProperties(
    /** Comma-separated list of Kafka broker addresses (host:port). */
    @field:NotBlank
    val bootstrapServers: String,
    /** Client properties passed through to Kafka, including `schema.registry.url` for Avro. */
    val properties: Map<String, String>,
    /** How clients authenticate to the brokers. */
    @field:Valid
    val security: Security,
    /** The trust settings of the TLS listener. */
    val ssl: Ssl,
    /** The settings of this service as a consumer. */
    @field:Valid
    val consumer: Consumer,
) {
    /** Schema Registry endpoint used by the Avro serializer and deserializer. */
    val schemaRegistryUrl: String
        get() = properties.getValue(SCHEMA_REGISTRY_URL)

    /**
     * Whether the serializer registers a schema it does not find; off in production, where the contracts' pipeline
     * registers every schema before the services start.
     */
    val autoRegisterSchemas: Boolean
        get() = properties.getValue(AUTO_REGISTER_SCHEMAS).toBooleanStrict()

    /** Whether the serializer writes with the latest schema registered for the topic, rather than looking up its own. */
    val useLatestSchemaVersion: Boolean
        get() = properties.getValue(USE_LATEST_VERSION).toBooleanStrict()

    /** The settings of a service as a Kafka consumer. */
    data class Consumer(
        /** Kafka consumer group id used by this service. */
        @field:NotBlank
        val groupId: String,
        /** Where to start reading when no committed offset exists. */
        @field:NotBlank
        val autoOffsetReset: String,
    )

    /**
     * Broker connection security. Key names mirror Spring Boot's own
     * `spring.kafka.security.*` so env overrides bind identically
     * (SPRING_KAFKA_SECURITY_PROTOCOL / KAFKA_SECURITY_PROTOCOL via yml).
     */
    data class Security(
        /**
         * PLAINTEXT (local dev) or SSL (cluster listener :9094). The base configuration gives
         * no default, so a deployment that forgets to name it fails to start rather than
         * falling back to plain text.
         */
        @field:NotBlank
        val protocol: String,
    )

    /**
     * TLS trust for the SSL listener. Scoped to the Kafka client on purpose:
     * a global JVM truststore would break the services' public-TLS calls
     * (Keycloak, Resend). Mirrors `spring.kafka.ssl.*` key names.
     */
    data class Ssl(
        /** Plain filesystem path to the truststore, e.g. /tls-kafka/truststore.p12. */
        val trustStoreLocation: String,
        /** The format of the truststore, such as `PKCS12`. */
        val trustStoreType: String,
        /** The password of the truststore. */
        val trustStorePassword: String,
    )

    private companion object {
        const val SCHEMA_REGISTRY_URL = "schema.registry.url"
        const val AUTO_REGISTER_SCHEMAS = "auto.register.schemas"
        const val USE_LATEST_VERSION = "use.latest.version"
    }
}
