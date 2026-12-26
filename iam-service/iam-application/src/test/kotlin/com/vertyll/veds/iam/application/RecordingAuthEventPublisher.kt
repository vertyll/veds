package com.vertyll.veds.iam.application

import com.vertyll.veds.iam.application.port.outbound.AuthEventPublisherPort
import com.vertyll.veds.iam.domain.model.User

internal class RecordingAuthEventPublisher : AuthEventPublisherPort {
    val published = mutableListOf<String>()

    override fun requestMail(
        to: String,
        templateName: String,
        variables: Map<String, String>,
        replyTo: String?,
        priority: Int,
        sagaId: String?,
    ) {
        published += "MailRequested($to,$templateName)"
    }

    override fun publishUserRegistered(user: User) {
        published += "UserRegistered(${user.email})"
    }

    override fun publishUserProfileUpdated(user: User) {
        published += "UserProfileUpdated(${user.email})"
    }
}
