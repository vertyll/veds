package com.vertyll.veds.apigateway

import com.vertyll.veds.apigateway.session.KeycloakSessions
import com.vertyll.veds.sharedflow.FlowId
import io.netty.handler.codec.http.HttpHeaderNames
import io.netty.handler.codec.http.HttpHeaderValues
import io.netty.handler.codec.http.websocketx.WebSocketClientHandshakeException
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.data.redis.core.ReactiveStringRedisTemplate
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseCookie
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest
import org.springframework.security.oauth2.client.endpoint.OAuth2RefreshTokenGrantRequest
import org.springframework.security.oauth2.client.endpoint.ReactiveOAuth2AccessTokenResponseClient
import org.springframework.security.oauth2.client.endpoint.TokenExchangeGrantRequest
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.core.OAuth2AccessToken
import org.springframework.security.oauth2.core.OAuth2AuthorizationException
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2ErrorCodes
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoderFactory
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.reactive.server.EntityExchangeResult
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.util.LinkedMultiValueMap
import org.springframework.util.MultiValueMap
import org.springframework.web.reactive.socket.client.ReactorNettyWebSocketClient
import org.springframework.web.util.UriComponentsBuilder
import reactor.core.publisher.Mono
import reactor.netty.DisposableServer
import reactor.netty.http.server.HttpServer
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestcontainersConfiguration::class)
internal class HostedSignInTest {
    @LocalServerPort
    private var port: Int = 0

    private val client: WebTestClient by lazy { WebTestClient.bindToServer().baseUrl("http://localhost:$port").build() }

    @Autowired
    private lateinit var redis: ReactiveStringRedisTemplate

    @MockitoBean
    private lateinit var accessTokens: ReactiveJwtDecoder

    @MockitoBean
    private lateinit var idTokenDecoders: ReactiveJwtDecoderFactory<ClientRegistration>

    @MockitoBean
    private lateinit var codeTokens: ReactiveOAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest>

    @MockitoBean
    private lateinit var refreshTokens: ReactiveOAuth2AccessTokenResponseClient<OAuth2RefreshTokenGrantRequest>

    @MockitoBean
    private lateinit var exchangedTokens: ReactiveOAuth2AccessTokenResponseClient<TokenExchangeGrantRequest>

    @MockitoBean
    private lateinit var keycloakSessions: KeycloakSessions

    private var refreshToken = ""

    @BeforeEach
    fun keycloakIssuesTokens() {
        received.clear()
        receivedFlowIds.clear()
        refreshToken = "refresh-token-${UUID.randomUUID()}"
        `when`(accessTokens.decode(ACCESS_TOKEN)).thenReturn(Mono.just(accessToken(ACCESS_TOKEN)))
        `when`(accessTokens.decode(REFRESHED_ACCESS_TOKEN)).thenReturn(Mono.just(accessToken(REFRESHED_ACCESS_TOKEN)))
        `when`(exchangedTokens.getTokenResponse(any())).thenAnswer { invocation ->
            val request = invocation.getArgument<TokenExchangeGrantRequest>(0)
            Mono.just(tokenResponse("exchanged-for-${request.clientRegistration.registrationId}", LIFETIME_SECONDS, null))
        }
        `when`(keycloakSessions.revoke(refreshToken)).thenReturn(Mono.empty())
    }

    @Test
    fun `authorize sends the browser to Keycloak with PKCE and keeps the request in a Lax cookie`() {
        val result =
            client
                .get()
                .uri("/auth/authorize?kc_action=UPDATE_PASSWORD")
                .exchange()
                .expectStatus()
                .isFound
                .expectBody()
                .returnResult()

        val location = requireNotNull(result.responseHeaders.location).toString()
        assertTrue(location.startsWith("http://localhost:9000/realms/veds/protocol/openid-connect/auth"))
        val query = queryOf(location)
        assertEquals("veds-api-gateway", query.getFirst("client_id"))
        assertEquals("S256", query.getFirst("code_challenge_method"))
        assertEquals("UPDATE_PASSWORD", query.getFirst("kc_action"))
        assertEquals("Lax", cookie(result, AUTH_REQUEST_COOKIE)?.sameSite)
        assertNull(cookie(result, SESSION_COOKIE))
    }

    @Test
    fun `authorize passes the reader's theme on to Keycloak`() {
        val result =
            client
                .get()
                .uri("/auth/authorize?theme=dark")
                .exchange()
                .expectStatus()
                .isFound
                .expectBody()
                .returnResult()

        assertEquals("dark", queryOf(requireNotNull(result.responseHeaders.location).toString()).getFirst("ui_theme"))
    }

    @Test
    fun `authorize drops a theme Keycloak's pages do not have`() {
        val result =
            client
                .get()
                .uri("/auth/authorize?theme=neon")
                .exchange()
                .expectStatus()
                .isFound
                .expectBody()
                .returnResult()

        assertNull(queryOf(requireNotNull(result.responseHeaders.location).toString()).getFirst("ui_theme"))
    }

    @Test
    fun `authorize passes on the language FastDo shows, and only a language tag`() {
        assertEquals("en", parameterSentFor("ui_locales", "en"))
        assertNull(parameterSentFor("ui_locales", "en&prompt=none"))
    }

    @Test
    fun `authorize opens the page for a new account when asked to`() {
        assertEquals("create", authorizationSentFor("register", "").getFirst("prompt"))
    }

    @Test
    fun `authorize passes on the removal of a credential named by its id`() {
        val action = "delete_credential:90062308-97cf-410a-afe5-06680a07a349"

        assertEquals(action, kcActionSentFor(action))
    }

    @Test
    fun `authorize drops an action the account page does not start`() {
        for (action in listOf("delete_account", "delete_credential", "delete_credential:otp")) {
            assertNull(kcActionSentFor(action), action)
        }
    }

    private fun kcActionSentFor(action: String): String? = parameterSentFor("kc_action", action)

    private fun parameterSentFor(
        name: String,
        value: String,
    ): String? = authorizationSentFor(name, value).getFirst(name)

    private fun authorizationSentFor(
        name: String,
        value: String,
    ): MultiValueMap<String, String> {
        val result =
            client
                .get()
                .uri { it.path("/auth/authorize").queryParam(name, value).build() }
                .exchange()
                .expectStatus()
                .isFound
                .expectBody()
                .returnResult()
        return queryOf(requireNotNull(result.responseHeaders.location).toString())
    }

    @Test
    fun `the probes are public and no other actuator endpoint is`() {
        client
            .get()
            .uri("/actuator/health/liveness")
            .exchange()
            .expectStatus()
            .isOk
        client
            .get()
            .uri("/actuator/metrics")
            .exchange()
            .expectStatus()
            .isUnauthorized
    }

    @Test
    fun `a callback with a state this browser was not given is refused`() {
        val browser = Browser()
        browser.send(client.get().uri("/auth/authorize"))

        val callback = browser.send(client.get().uri("/auth/callback?code=code&state=forged"))

        assertTrue(requireNotNull(callback.responseHeaders.location).toString().endsWith("error=state_mismatch"))
    }

    @Test
    fun `a sign-in returns to the page of FastDo it was started from`() {
        signedIn(
            LIFETIME_SECONDS,
            returnTo = "/projects/7?tab=tasks",
            landing = "http://localhost:4200/projects/7?tab=tasks",
        )
    }

    @Test
    fun `a sign-in never returns to a page elsewhere`() {
        signedIn(LIFETIME_SECONDS, returnTo = "//evil.test/")
    }

    @Test
    fun `signing in gives a Strict session cookie and keeps the tokens encrypted in Redis`() {
        val browser = signedIn(LIFETIME_SECONDS)

        assertEquals("Strict", browser.cookies[SESSION_COOKIE]?.sameSite)
        assertTrue(requireNotNull(browser.cookies[SESSION_COOKIE]).maxAge.isNegative, "a session cookie, without Max-Age")
        browser
            .send(client.get().uri("/auth/session"))
            .also { assertEquals(HttpStatus.OK, it.status) }
            .also { assertTrue(String(requireNotNull(it.responseBodyContent)).contains(EMAIL)) }
        val keys =
            redis
                .keys("veds:session:*")
                .collectList()
                .block()
                .orEmpty()
        assertTrue(keys.isNotEmpty())
        val stored =
            keys
                .flatMap { key ->
                    redis
                        .opsForHash<String, String>()
                        .values(key)
                        .collectList()
                        .block()
                        .orEmpty()
                }.joinToString()
        assertTrue(!stored.contains(refreshToken) && !stored.contains(ACCESS_TOKEN))
    }

    @Test
    fun `each service receives a token exchanged for its own audience, once per session`() {
        val browser = signedIn(LIFETIME_SECONDS)

        browser.send(client.get().uri("/tasks/1"))
        browser.send(client.get().uri("/tasks/2"))
        browser.send(client.get().uri("/translations/1"))

        assertEquals(
            listOf(
                "/tasks/1" to "Bearer exchanged-for-veds-project-management-service",
                "/tasks/2" to "Bearer exchanged-for-veds-project-management-service",
                "/translations/1" to "Bearer exchanged-for-veds-translation-service",
            ),
            received.toList(),
        )
        verify(exchangedTokens, times(2)).getTokenResponse(any())
    }

    @Test
    fun `a client with its own token gets an exchanged token and no session`() {
        val result =
            client
                .get()
                .uri("/tasks/1")
                .header("Authorization", "Bearer $ACCESS_TOKEN")
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .returnResult()

        assertEquals(listOf("/tasks/1" to "Bearer exchanged-for-veds-project-management-service"), received.toList())
        assertNull(cookie(result, SESSION_COOKIE))
    }

    @Test
    fun `the flow id of a request goes on to the service and comes back, once`() {
        client
            .get()
            .uri("/tasks/1")
            .header("Authorization", "Bearer $ACCESS_TOKEN")
            .header(FlowId.HEADER, "flow-7")
            .exchange()
            .expectStatus()
            .isOk
            .expectHeader()
            .valueEquals(FlowId.HEADER, "flow-7")

        assertEquals(listOf("flow-7"), receivedFlowIds.toList())
    }

    @Test
    fun `a request the gateway refuses returns a flow id too`() {
        client
            .get()
            .uri("/tasks/1")
            .exchange()
            .expectStatus()
            .isUnauthorized
            .expectHeader()
            .exists(FlowId.HEADER)
    }

    @Test
    @ExtendWith(OutputCaptureExtension::class)
    fun `what the gateway logs for a request stands under its flow id`(output: CapturedOutput) {
        `when`(refreshTokens.getTokenResponse(any()))
            .thenReturn(Mono.error(OAuth2AuthorizationException(OAuth2Error(OAuth2ErrorCodes.INVALID_GRANT))))
        val browser = signedIn(EXPIRING_SECONDS)

        browser.send(client.get().uri("/tasks/1").header(FlowId.HEADER, "flow-8"))

        val logged = output.lines().single { "Keycloak refused the refresh" in it }
        assertTrue("[flow-8]" in logged, logged)
    }

    @Test
    fun `a request without a session or a token reaches no service`() {
        client
            .get()
            .uri("/tasks/1")
            .exchange()
            .expectStatus()
            .isUnauthorized

        assertTrue(received.isEmpty())
    }

    @Test
    fun `an access token about to expire is refreshed before the exchange`() {
        `when`(refreshTokens.getTokenResponse(any()))
            .thenReturn(Mono.just(tokenResponse(REFRESHED_ACCESS_TOKEN, LIFETIME_SECONDS, refreshToken)))
        val browser = signedIn(EXPIRING_SECONDS)

        assertEquals(HttpStatus.OK, browser.send(client.get().uri("/tasks/1")).status)
        verify(refreshTokens).getTokenResponse(any())
    }

    @Test
    fun `a session whose refresh Keycloak refuses ends`() {
        `when`(refreshTokens.getTokenResponse(any()))
            .thenReturn(Mono.error(OAuth2AuthorizationException(OAuth2Error(OAuth2ErrorCodes.INVALID_GRANT))))
        val browser = signedIn(EXPIRING_SECONDS)

        assertEquals(HttpStatus.UNAUTHORIZED, browser.send(client.get().uri("/tasks/1")).status)
        assertEquals(HttpStatus.NO_CONTENT, browser.send(client.get().uri("/auth/session")).status)
        assertTrue(received.isEmpty())
    }

    @Test
    fun `logout revokes the refresh token and ends the session`() {
        val browser = signedIn(LIFETIME_SECONDS)
        val csrfToken = csrfToken(browser)

        assertEquals(HttpStatus.NO_CONTENT, browser.send(client.post().uri("/auth/logout").header(CSRF_HEADER, csrfToken)).status)
        verify(keycloakSessions).revoke(refreshToken)
        assertEquals(HttpStatus.NO_CONTENT, browser.send(client.get().uri("/auth/session")).status)
    }

    @Test
    fun `logout without a session revokes nothing`() {
        val browser = Browser()
        val csrfToken = csrfToken(browser)

        assertEquals(HttpStatus.NO_CONTENT, browser.send(client.post().uri("/auth/logout").header(CSRF_HEADER, csrfToken)).status)
        verify(keycloakSessions, never()).revoke(anyString())
    }

    @Test
    fun `the session hands over a CSRF token, kept in a Secure, HttpOnly, Strict host cookie`() {
        val result = Browser().send(client.get().uri("/auth/session").header(HttpHeaders.ORIGIN, FRONT_END))

        assertNotNull(result.responseHeaders.getFirst(CSRF_HEADER))
        assertTrue(CSRF_HEADER in result.responseHeaders.accessControlExposeHeaders)
        val cookie = requireNotNull(cookie(result, CSRF_COOKIE))
        assertTrue(cookie.isSecure && cookie.isHttpOnly)
        assertEquals("Strict", cookie.sameSite)
        assertEquals("/", cookie.path)
        assertNull(cookie.domain)
    }

    @Test
    fun `a session write without the CSRF token is refused with a problem document`() {
        val browser = signedIn(LIFETIME_SECONDS)
        csrfToken(browser)

        val result = browser.send(client.post().uri("/tasks"))

        assertEquals(HttpStatus.FORBIDDEN, result.status)
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON, result.responseHeaders.contentType)
        assertTrue(String(requireNotNull(result.responseBodyContent)).contains(CSRF_TOKEN_INVALID))
        assertTrue(received.isEmpty())
    }

    @Test
    fun `a session write with a token the gateway did not issue is refused`() {
        val browser = signedIn(LIFETIME_SECONDS)
        csrfToken(browser)

        val result = browser.send(client.post().uri("/tasks").header(CSRF_HEADER, "forged"))

        assertEquals(HttpStatus.FORBIDDEN, result.status)
        assertTrue(String(requireNotNull(result.responseBodyContent)).contains(CSRF_TOKEN_INVALID))
        assertTrue(received.isEmpty())
    }

    @Test
    fun `a session write with the CSRF token reaches the service`() {
        val browser = signedIn(LIFETIME_SECONDS)
        val csrfToken = csrfToken(browser)

        assertEquals(HttpStatus.OK, browser.send(client.post().uri("/tasks").header(CSRF_HEADER, csrfToken)).status)
        assertEquals(listOf("/tasks" to "Bearer exchanged-for-veds-project-management-service"), received.toList())
    }

    @Test
    fun `a session write with another authorization scheme still needs the CSRF token`() {
        val browser = signedIn(LIFETIME_SECONDS)
        csrfToken(browser)

        val result = browser.send(client.post().uri("/tasks").header(HttpHeaders.AUTHORIZATION, "Basic YWRhOnNlY3JldA=="))

        assertEquals(HttpStatus.FORBIDDEN, result.status)
        assertTrue(received.isEmpty())
    }

    @Test
    fun `a write with a bearer token needs no CSRF token`() {
        client
            .post()
            .uri("/tasks")
            .header(HttpHeaders.AUTHORIZATION, "Bearer $ACCESS_TOKEN")
            .exchange()
            .expectStatus()
            .isOk

        assertEquals(listOf("/tasks" to "Bearer exchanged-for-veds-project-management-service"), received.toList())
    }

    @Test
    fun `a WebSocket handshake from the front-end's origin reaches the service with the session's token`() {
        val browser = signedIn(LIFETIME_SECONDS)

        assertEquals(WEBSOCKET_GREETING, openWebSocket(browser, FRONT_END))
        assertEquals(listOf(WEBSOCKET_PATH to "Bearer exchanged-for-veds-notification-service"), received.toList())
    }

    @Test
    fun `a WebSocket handshake from another site is refused before it reaches the service`() {
        val browser = signedIn(LIFETIME_SECONDS)

        val refused = assertFailsWith<WebSocketClientHandshakeException> { openWebSocket(browser, "https://attacker.example") }

        assertEquals(HttpStatus.FORBIDDEN.value(), refused.response().status().code())
        assertTrue(received.isEmpty())
    }

    @Test
    fun `a WebSocket handshake from a sibling origin of the same site is refused`() {
        val browser = signedIn(LIFETIME_SECONDS)

        val refused = assertFailsWith<WebSocketClientHandshakeException> { openWebSocket(browser, "http://sibling.localhost:4200") }

        assertEquals(HttpStatus.FORBIDDEN.value(), refused.response().status().code())
        assertTrue(received.isEmpty())
    }

    private fun openWebSocket(
        browser: Browser,
        origin: String,
    ): String? {
        val headers =
            HttpHeaders().apply {
                set(HttpHeaders.ORIGIN, origin)
                set(HttpHeaders.COOKIE, browser.cookies.values.joinToString("; ") { "${it.name}=${it.value}" })
            }
        val greeting = AtomicReference<String>()
        ReactorNettyWebSocketClient()
            .execute(URI.create("ws://localhost:$port$WEBSOCKET_PATH"), headers) { session ->
                session
                    .receive()
                    .next()
                    .doOnNext { greeting.set(it.payloadAsText) }
                    .then()
            }.block(WEBSOCKET_TIMEOUT)
        return greeting.get()
    }

    private fun csrfToken(browser: Browser): String =
        requireNotNull(browser.send(client.get().uri("/auth/session")).responseHeaders.getFirst(CSRF_HEADER)) {
            "GET /auth/session hands over no CSRF token"
        }

    private fun signedIn(
        accessTokenLifetimeSeconds: Long,
        returnTo: String? = null,
        landing: String = "http://localhost:4200/",
    ): Browser {
        val browser = Browser()
        val authorize =
            if (returnTo == null) client.get().uri("/auth/authorize") else client.get().uri("/auth/authorize?return_to={page}", returnTo)
        val location = requireNotNull(browser.send(authorize).responseHeaders.location)
        val authorization = queryOf(location.toString())
        val idToken = idToken(requireNotNull(authorization.getFirst("nonce")))
        `when`(idTokenDecoders.createDecoder(any())).thenReturn(ReactiveJwtDecoder { Mono.just(idToken) })
        `when`(codeTokens.getTokenResponse(any()))
            .thenReturn(Mono.just(tokenResponse(ACCESS_TOKEN, accessTokenLifetimeSeconds, refreshToken)))

        val callback =
            browser.send(client.get().uri("/auth/callback?code=code&state={state}", requireNotNull(authorization.getFirst("state"))))

        assertEquals(HttpStatus.FOUND, callback.status)
        assertEquals(landing, callback.responseHeaders.location.toString())
        assertNotNull(browser.cookies[SESSION_COOKIE])
        return browser
    }

    private class Browser {
        val cookies = linkedMapOf<String, ResponseCookie>()

        fun send(request: WebTestClient.RequestHeadersSpec<*>): EntityExchangeResult<ByteArray> {
            cookies.values.forEach { request.cookie(it.name, it.value) }
            val result = request.exchange().expectBody().returnResult()
            result.responseCookies.values.flatten().forEach {
                if (it.maxAge.isZero) cookies.remove(it.name) else cookies[it.name] = it
            }
            return result
        }
    }

    private fun cookie(
        result: EntityExchangeResult<*>,
        name: String,
    ): ResponseCookie? = result.responseCookies.getFirst(name)

    private fun tokenResponse(
        accessToken: String,
        lifetimeSeconds: Long,
        refreshToken: String?,
    ): OAuth2AccessTokenResponse =
        OAuth2AccessTokenResponse
            .withToken(accessToken)
            .tokenType(OAuth2AccessToken.TokenType.BEARER)
            .expiresIn(lifetimeSeconds)
            .scopes(setOf("openid", "profile", "email"))
            .apply { if (refreshToken != null) refreshToken(refreshToken) }
            .additionalParameters(mapOf(OidcParameterNames.ID_TOKEN to ID_TOKEN))
            .build()

    private fun idToken(nonce: String): Jwt =
        Jwt
            .withTokenValue(ID_TOKEN)
            .header("alg", "RS256")
            .issuer("http://localhost:9000/realms/veds")
            .subject(SUBJECT)
            .audience(listOf("veds-api-gateway"))
            .claim("email", EMAIL)
            .claim("nonce", nonce)
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(LIFETIME_SECONDS))
            .build()

    private fun accessToken(value: String): Jwt =
        Jwt
            .withTokenValue(value)
            .header("alg", "RS256")
            .subject(SUBJECT)
            .audience(listOf("veds-api-gateway"))
            .claim("email", EMAIL)
            .claim("realm_access", mapOf("roles" to listOf("USER", "offline_access")))
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(LIFETIME_SECONDS))
            .build()

    private fun queryOf(location: String): MultiValueMap<String, String> =
        UriComponentsBuilder
            .fromUri(URI.create(location))
            .build()
            .queryParams
            .mapValuesTo(LinkedMultiValueMap()) { (_, values) -> values.map { URLDecoder.decode(it, StandardCharsets.UTF_8) } }

    companion object {
        private const val ACCESS_TOKEN = "access-token"
        private const val REFRESHED_ACCESS_TOKEN = "refreshed-access-token"
        private const val ID_TOKEN = "id-token"
        private const val SUBJECT = "7d1c9a52-3a43-4c34-9a8f-2f5d7c6f1b10"
        private const val EMAIL = "ada@veds.local"
        private const val SESSION_COOKIE = "__Host-VEDS_SESSION"
        private const val AUTH_REQUEST_COOKIE = "KEYCLOAK_AUTH_REQUEST"
        private const val CSRF_COOKIE = "__Host-XSRF-TOKEN"
        private const val CSRF_HEADER = "X-XSRF-TOKEN"
        private const val CSRF_TOKEN_INVALID = "common.csrfTokenInvalid"
        private const val FRONT_END = "http://localhost:4200"
        private const val WEBSOCKET_PATH = "/ws/notifications"
        private const val WEBSOCKET_GREETING = "connected"
        private val WEBSOCKET_TIMEOUT = Duration.ofSeconds(10)
        private const val LIFETIME_SECONDS = 300L
        private const val EXPIRING_SECONDS = 5L

        private val receivedFlowIds = ConcurrentLinkedQueue<String>()
        private val received = ConcurrentLinkedQueue<Pair<String, String?>>()
        private val service: DisposableServer =
            HttpServer
                .create()
                .port(0)
                .handle { request, response ->
                    val flowId = request.requestHeaders().get(FlowId.HEADER)
                    receivedFlowIds.add(flowId)
                    // A service returns the id as well, and the gateway must not repeat it.
                    response.header(FlowId.HEADER, flowId)
                    received.add(request.uri() to request.requestHeaders().get(HttpHeaderNames.AUTHORIZATION))
                    if (request.requestHeaders().containsValue(HttpHeaderNames.UPGRADE, HttpHeaderValues.WEBSOCKET, true)) {
                        response.sendWebsocket { _, outbound -> outbound.sendString(Mono.just(WEBSOCKET_GREETING)) }
                    } else {
                        response.sendString(Mono.just("{}"))
                    }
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
