package com.vertyll.veds.apigateway.security

import com.vertyll.veds.apigateway.config.GatewayCorsProperties
import com.vertyll.veds.shared.web.security.ReactiveKeycloakJwtAuthenticationConverter
import com.vertyll.veds.sharedflow.FlowId
import org.springframework.boot.web.server.autoconfigure.ServerProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity
import org.springframework.security.config.web.server.SecurityWebFiltersOrder
import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.oauth2.client.ReactiveOAuth2AuthorizedClientManager
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder
import org.springframework.security.web.server.SecurityWebFilterChain
import org.springframework.security.web.server.csrf.CsrfWebFilter
import org.springframework.security.web.server.util.matcher.AndServerWebExchangeMatcher
import org.springframework.security.web.server.util.matcher.NegatedServerWebExchangeMatcher
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.reactive.CorsConfigurationSource
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource

@Configuration
@EnableWebFluxSecurity
internal class SecurityConfig(
    private val jsonAuthenticationEntryPoint: JsonAuthenticationEntryPoint,
    private val jsonAccessDeniedHandler: JsonAccessDeniedHandler,
    private val reactiveKeycloakJwtConverter: ReactiveKeycloakJwtAuthenticationConverter,
) {
    @Bean
    fun springSecurityFilterChain(
        http: ServerHttpSecurity,
        hostedSignIn: HostedSignIn,
        authorizedClientManager: ReactiveOAuth2AuthorizedClientManager,
        accessTokens: ReactiveJwtDecoder,
        server: ServerProperties,
    ): SecurityWebFilterChain =
        http
            .csrf { csrf ->
                csrf
                    .csrfTokenRepository(CsrfTokenCookie.repository(secure = server.reactive.session.cookie.secure == true))
                    .requireCsrfProtectionMatcher(
                        AndServerWebExchangeMatcher(
                            CsrfWebFilter.DEFAULT_CSRF_MATCHER,
                            NegatedServerWebExchangeMatcher(BearerTokenRequests()),
                        ),
                    ).accessDeniedHandler(jsonAccessDeniedHandler)
            }.formLogin { it.disable() }
            .httpBasic { it.disable() }
            .exceptionHandling {
                it.authenticationEntryPoint(jsonAuthenticationEntryPoint)
            }.authorizeExchange { exchanges ->
                exchanges
                    .pathMatchers(*PUBLIC_AUTH_ENDPOINTS)
                    .permitAll()
                    .pathMatchers(*SWAGGER_ENDPOINTS)
                    .permitAll()
                    .pathMatchers(HEALTH_ENDPOINTS)
                    .permitAll()
                    .pathMatchers(*PROTECTED_AUTH_ENDPOINTS)
                    .authenticated()
                    .pathMatchers(*ROLE_ADMIN_ENDPOINTS)
                    .authenticated()
                    .pathMatchers(PERMISSION_ENDPOINTS)
                    .authenticated()
                    .pathMatchers(ROLE_USER_ENDPOINTS)
                    .authenticated()
                    .pathMatchers(*USER_ID_ENDPOINT)
                    .authenticated()
                    .pathMatchers(MAIL_ENDPOINTS)
                    .authenticated()
                    .pathMatchers(PUBLIC_TRANSLATION_ENDPOINTS)
                    .permitAll()
                    .pathMatchers(*PROJECT_MANAGEMENT_ENDPOINTS)
                    .authenticated()
                    .pathMatchers(FILE_ENDPOINTS)
                    .authenticated()
                    .pathMatchers(*NOTIFICATION_ENDPOINTS)
                    .authenticated()
                    .anyExchange()
                    .authenticated()
            }.oauth2Login(hostedSignIn::configure)
            .oauth2ResourceServer { oauth2 ->
                oauth2.jwt { jwt ->
                    jwt.jwtAuthenticationConverter(reactiveKeycloakJwtConverter)
                }
            }.addFilterBefore(
                SessionAccessTokenFilter(authorizedClientManager, accessTokens, reactiveKeycloakJwtConverter),
                SecurityWebFiltersOrder.EXCEPTION_TRANSLATION,
            ).build()

    @Bean
    fun corsConfigurationSource(properties: GatewayCorsProperties): CorsConfigurationSource {
        val configuration = CorsConfiguration()
        configuration.allowedOrigins = properties.allowedOrigins
        configuration.allowedMethods = properties.allowedMethods
        configuration.allowedHeaders = properties.allowedHeaders
        configuration.allowCredentials = properties.allowCredentials
        configuration.exposedHeaders = listOf(CsrfTokenCookie.HEADER, FlowId.HEADER)

        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", configuration)
        return source
    }

    private companion object {
        private val PUBLIC_AUTH_ENDPOINTS =
            arrayOf(
                "/auth/authorize",
                "/auth/callback",
                "/auth/session",
                "/auth/logout",
            )

        private val SWAGGER_ENDPOINTS =
            arrayOf(
                "/swagger-ui.html",
                "/api-docs/**",
                "/v3/api-docs/**",
                "/swagger-ui/**",
            )

        private const val HEALTH_ENDPOINTS = "/actuator/health/**"

        private val PROTECTED_AUTH_ENDPOINTS =
            arrayOf(
                "/auth/me",
                "/auth/me/permissions",
            )

        private val ROLE_ADMIN_ENDPOINTS =
            arrayOf(
                "/users/{userId}/roles/{roleName}",
                "/users/{userId}/roles/{roleName}/",
            )
        private const val ROLE_USER_ENDPOINTS = "/roles/**"

        private const val PERMISSION_ENDPOINTS = "/permissions/**"

        private val USER_ID_ENDPOINT =
            arrayOf(
                "/users/{id}",
                "/users/{id}/",
            )

        private const val MAIL_ENDPOINTS = "/mail/**"

        private val PROJECT_MANAGEMENT_ENDPOINTS =
            arrayOf(
                "/projects/**",
                "/project-types/**",
                "/project-roles/**",
                "/project-invitations/**",
                "/tasks/**",
                "/task-comments/**",
                "/task-links/**",
                "/work-log-entries/**",
                "/sprints/**",
            )

        private const val FILE_ENDPOINTS = "/files/**"

        private const val PUBLIC_TRANSLATION_ENDPOINTS = "/translations/**"

        private val NOTIFICATION_ENDPOINTS =
            arrayOf(
                "/notifications/**",
                "/ws/notifications/**",
            )
    }
}
