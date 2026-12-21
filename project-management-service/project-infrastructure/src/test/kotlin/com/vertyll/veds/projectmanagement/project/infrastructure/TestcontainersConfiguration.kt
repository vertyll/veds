package com.vertyll.veds.projectmanagement.project.infrastructure

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.test.context.DynamicPropertyRegistrar
import org.testcontainers.kafka.ConfluentKafkaContainer
import org.testcontainers.postgresql.PostgreSQLContainer
import java.time.Duration

@TestConfiguration(proxyBeanMethods = false)
internal class TestcontainersConfiguration {
    @Bean
    @ServiceConnection
    fun postgresContainer(): PostgreSQLContainer =
        PostgreSQLContainer(POSTGRES_IMAGE)
            .withStartupTimeout(Duration.ofMinutes(2))
            .withStartupAttempts(3)
            .withDatabaseName("project_management_service_test")
            .withUsername("postgres")
            .withPassword("postgres")

    @Bean
    fun kafkaContainer(): ConfluentKafkaContainer =
        ConfluentKafkaContainer(KAFKA_IMAGE)
            .withStartupTimeout(Duration.ofMinutes(2))
            .withStartupAttempts(3)

    // The messaging library binds its own spring.kafka.* properties rather than Spring Boot's Kafka
    // autoconfiguration, so no @ServiceConnection reaches it and the broker's address is given as a property
    @Bean
    fun kafkaProperties(kafka: ConfluentKafkaContainer): DynamicPropertyRegistrar =
        DynamicPropertyRegistrar { registry ->
            registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers)
        }

    private companion object {
        // Kept equal to docker-compose.local.yml and the deployment.
        private const val POSTGRES_IMAGE = "postgres:18.7-alpine"
        private const val KAFKA_IMAGE = "confluentinc/cp-kafka:8.4.1"
    }
}
