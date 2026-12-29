package com.vertyll.veds.iam.application.service.query

import com.vertyll.veds.iam.application.dto.CredentialReference
import com.vertyll.veds.iam.application.dto.SecuritySettingsResponse
import com.vertyll.veds.iam.application.dto.TwoFactorResponse
import com.vertyll.veds.iam.application.port.inbound.query.SecurityQueryUseCase
import com.vertyll.veds.iam.application.port.outbound.IdentityProviderPort
import java.util.UUID

class SecurityQueryService(
    private val identityProvider: IdentityProviderPort,
) : SecurityQueryUseCase {
    override fun getSecuritySettings(keycloakId: UUID): SecuritySettingsResponse {
        val factors = identityProvider.credentialTypes(keycloakId)

        return SecuritySettingsResponse(
            twoFactor =
                TwoFactorResponse(
                    enabled = OTP_CREDENTIAL in factors,
                    factors = factors.sorted(),
                    credential = identityProvider.credentialId(keycloakId, OTP_CREDENTIAL)?.let(::CredentialReference),
                ),
        )
    }

    private companion object {
        const val OTP_CREDENTIAL = "otp"
    }
}
