package com.vertyll.veds.iam.application.dto

/**
 * The caller's second factor: whether it is on, the credential types Keycloak holds, and the one-time-password
 * credential, whose id Keycloak's `delete_credential` action takes to turn the second factor off.
 */
data class TwoFactorResponse(
    val enabled: Boolean,
    val factors: List<String>,
    val credential: CredentialReference?,
)
