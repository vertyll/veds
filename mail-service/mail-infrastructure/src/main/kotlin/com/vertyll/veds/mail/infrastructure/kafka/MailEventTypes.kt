package com.vertyll.veds.mail.infrastructure.kafka

/** The CloudEvents types of the messages this service publishes. */
internal object MailEventTypes {
    const val MAIL_SENT = "com.vertyll.veds.mail.sent"
    const val MAIL_FAILED = "com.vertyll.veds.mail.failed"
}
