package com.vertyll.veds.mail.application.port.inbound

import com.vertyll.veds.mail.application.dto.EmailLogResponse
import com.vertyll.veds.mail.application.dto.PagedResponse
import com.vertyll.veds.mail.domain.model.EmailTemplate
import com.vertyll.veds.mail.domain.model.PageRequest

interface EmailUseCase {
    fun sendEmail(
        to: String,
        template: EmailTemplate,
        variables: Map<String, String>,
        replyTo: String? = null,
    ): Boolean

    fun getEmailLogs(pageRequest: PageRequest): PagedResponse<EmailLogResponse>
}
