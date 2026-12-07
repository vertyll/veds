package com.vertyll.veds.shared.messaging.kafka

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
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

    companion object {
        // Kept equal to docker-compose.local.yml and the deployment.
        const val POSTGRES_IMAGE = "postgres:18.7-alpine"
        const val KAFKA_IMAGE = "confluentinc/cp-kafka:8.4.1"
    }
}
