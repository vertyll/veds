package com.vertyll.veds.apigateway

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.containers.GenericContainer
import java.time.Duration

@TestConfiguration(proxyBeanMethods = false)
internal class TestcontainersConfiguration {
    @Bean
    @ServiceConnection(name = "redis")
    fun redisContainer(): GenericContainer<*> =
        GenericContainer(REDIS_IMAGE)
            .withStartupTimeout(Duration.ofMinutes(2))
            .withStartupAttempts(3)
            .withExposedPorts(REDIS_PORT)

    private companion object {
        // Kept equal to docker-compose.local.yml and the deployment.
        private const val REDIS_IMAGE = "redis:8.12.1-alpine"
        private const val REDIS_PORT = 6379
    }
}
