package com.vertyll.veds.iam.infrastructure.kafka

/** The CloudEvents types of the messages this service publishes. */
internal object IamEventTypes {
    const val USER_REGISTERED = "com.vertyll.veds.user.registered"
    const val USER_PROFILE_UPDATED = "com.vertyll.veds.user.profile_updated"
    const val ROLE_PERMISSIONS_CHANGED = "com.vertyll.veds.role.permissions_changed"
    const val MAIL_REQUESTED = "com.vertyll.veds.mail.requested"
}
