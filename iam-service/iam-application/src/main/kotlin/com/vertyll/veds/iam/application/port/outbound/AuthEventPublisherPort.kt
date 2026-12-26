package com.vertyll.veds.iam.application.port.outbound

import com.vertyll.veds.iam.domain.model.User

@Suppress("kotlin:S6517")
interface AuthEventPublisherPort {
    fun requestMail(
        to: String,
        templateName: String,
        variables: Map<String, String>,
        replyTo: String? = null,
        priority: Int = 0,
        sagaId: String? = null,
    )

    /** Announces [user], who has an account in Keycloak and is already stored. */
    fun publishUserRegistered(user: User)

    /** Announces the state [user] was last stored with. */
    fun publishUserProfileUpdated(user: User)
}
