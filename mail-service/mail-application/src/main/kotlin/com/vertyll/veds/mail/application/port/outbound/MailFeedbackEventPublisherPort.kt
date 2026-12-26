package com.vertyll.veds.mail.application.port.outbound

interface MailFeedbackEventPublisherPort {
    fun publishMailSent(
        originSagaId: String,
        requestId: String,
    )

    fun publishMailFailed(
        originSagaId: String,
        requestId: String,
        error: String,
    )
}
