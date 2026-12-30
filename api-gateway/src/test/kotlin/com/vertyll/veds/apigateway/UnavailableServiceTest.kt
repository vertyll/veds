package com.vertyll.veds.apigateway

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.reactive.server.WebTestClient
import java.net.ServerSocket

/** What a browser receives when the service behind the gateway does not run. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration::class)
internal class UnavailableServiceTest {
    @LocalServerPort
    private var port: Int = 0

    @Test
    fun `a service that does not answer is unavailable, not a failure of the gateway`() {
        WebTestClient
            .bindToServer()
            .baseUrl("http://localhost:$port")
            .build()
            .get()
            .uri("/translations/en")
            .exchange()
            .expectStatus()
            .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
            .expectHeader()
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .expectBody()
            .jsonPath("$.code")
            .isEqualTo("common.serviceUnavailable")
            .jsonPath("$.title")
            .isEqualTo("Service Unavailable")
    }

    private companion object {
        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            val freePort = ServerSocket(0).use { it.localPort }
            listOf("iam", "mail", "project-management", "translation", "file", "notification").forEach { name ->
                registry.add("application.gateway.services.$name") { "http://localhost:$freePort" }
            }
        }
    }
}
