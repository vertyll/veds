package com.vertyll.veds.apigateway.security

import org.springframework.security.config.web.server.ServerHttpSecurity
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizedClientRepository
import org.springframework.security.web.server.util.matcher.PathPatternParserServerWebExchangeMatcher
import org.springframework.stereotype.Component

/**
 * The sign-in the gateway hosts for browsers: the authorization request it sends to Keycloak, where
 * it keeps that request until the callback, where the clients it is given end up, and where the
 * browser goes afterwards.
 */
@Component
internal class HostedSignIn(
    private val clientRegistrations: ReactiveClientRegistrationRepository,
    private val authorizedClients: ServerOAuth2AuthorizedClientRepository,
    private val authorizationRequests: CookieAuthorizationRequestRepository,
    private val signInRedirects: SignInRedirects,
) {
    fun configure(login: ServerHttpSecurity.OAuth2LoginSpec) {
        login
            .authorizationRequestResolver(HostedSignInRequests(clientRegistrations))
            .authorizationRequestRepository(authorizationRequests)
            .authenticationMatcher(PathPatternParserServerWebExchangeMatcher(CALLBACK_PATH))
            .authorizedClientRepository(authorizedClients)
            .authenticationSuccessHandler(signInRedirects)
            .authenticationFailureHandler(signInRedirects)
    }

    private companion object {
        const val CALLBACK_PATH = "/auth/callback"
    }
}
