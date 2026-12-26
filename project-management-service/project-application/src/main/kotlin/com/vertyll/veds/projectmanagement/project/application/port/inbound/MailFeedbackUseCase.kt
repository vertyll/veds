package com.vertyll.veds.projectmanagement.project.application.port.inbound

interface MailFeedbackUseCase {
    fun handleMailSent(sagaId: String?)

    fun handleMailFailed(
        sagaId: String?,
        error: String,
    )
}
