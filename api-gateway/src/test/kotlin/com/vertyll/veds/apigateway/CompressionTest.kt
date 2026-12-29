package com.vertyll.veds.apigateway

import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import reactor.core.publisher.Mono
import reactor.netty.DisposableServer
import reactor.netty.http.server.HttpServer
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.assertEquals

/** An answer of a service as a browser receives it through the gateway. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration::class)
internal class CompressionTest {
    @LocalServerPort
    private var port: Int = 0

    @Test
    fun `the gateway compresses a large answer of a service`() {
        val answer =
            HttpClient.newHttpClient().use { http ->
                http.send(
                    HttpRequest
                        .newBuilder(URI.create("http://localhost:$port/translations/en"))
                        .header(HttpHeaders.ACCEPT_ENCODING, "gzip")
                        .build(),
                    HttpResponse.BodyHandlers.discarding(),
                )
            }

        assertEquals(listOf("gzip"), answer.headers().allValues(HttpHeaders.CONTENT_ENCODING))
        assertEquals(listOf(ETAG), answer.headers().allValues(HttpHeaders.ETAG))
    }

    private companion object {
        private const val ETAG = "W/\"7\""
        private val catalogue = """{"entries": {"common.save": "${"Save ".repeat(1_000)}"}}"""
        private val service: DisposableServer =
            HttpServer
                .create()
                .port(0)
                .handle { _, response ->
                    response
                        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .header(HttpHeaders.CONTENT_LENGTH, catalogue.length.toString())
                        .header(HttpHeaders.ETAG, ETAG)
                        .sendString(Mono.just(catalogue))
                }.bindNow()

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            listOf("iam", "mail", "project-management", "translation", "file", "notification").forEach { name ->
                registry.add("application.gateway.services.$name") { "http://localhost:${service.port()}" }
            }
        }

        @JvmStatic
        @AfterAll
        fun stop() {
            service.disposeNow()
        }
    }
}
