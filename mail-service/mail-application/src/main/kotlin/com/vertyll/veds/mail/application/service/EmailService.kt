package com.vertyll.veds.mail.application.service

import com.vertyll.veds.mail.application.dto.EmailLogResponse
import com.vertyll.veds.mail.application.dto.PagedResponse
import com.vertyll.veds.mail.application.port.inbound.EmailUseCase
import com.vertyll.veds.mail.application.port.outbound.MailSenderPort
import com.vertyll.veds.mail.application.port.outbound.TemplateRendererPort
import com.vertyll.veds.mail.application.port.outbound.UseCaseLogger
import com.vertyll.veds.mail.domain.model.EmailLog
import com.vertyll.veds.mail.domain.model.EmailStatus
import com.vertyll.veds.mail.domain.model.EmailTemplate
import com.vertyll.veds.mail.domain.model.PageRequest
import com.vertyll.veds.mail.domain.model.SenderAddress
import com.vertyll.veds.mail.domain.repository.EmailLogRepository
import java.time.Instant

class EmailService(
    private val mailSender: MailSenderPort,
    private val templateRenderer: TemplateRendererPort,
    private val emailLogRepository: EmailLogRepository,
    private val senderAddress: SenderAddress,
    private val logger: UseCaseLogger,
) : EmailUseCase {
    override fun sendEmail(
        to: String,
        template: EmailTemplate,
        variables: Map<String, String>,
        replyTo: String?,
    ): Boolean {
        val subject = template.subject

        try {
            logger.info(LOG_SENDING_EMAIL, template.templateName, subject)
            logger.debug(LOG_RECIPIENT, template.templateName, to)

            val htmlContent = templateRenderer.render(template.templateName, variables)
            mailSender.sendHtml(
                from = senderAddress.value,
                to = to,
                subject = subject,
                htmlContent = htmlContent,
                replyTo = replyTo,
            )

            saveEmailLog(
                recipient = to,
                subject = subject,
                templateName = template.templateName,
                variables = formatVariablesForStorage(variables),
                replyTo = replyTo,
                success = true,
            )

            return true
        } catch (e: Exception) {
            logger.error(LOG_SEND_FAILURE, template.templateName, subject, e)
            logger.debug(LOG_RECIPIENT, template.templateName, to)

            saveEmailLog(
                recipient = to,
                subject = subject,
                templateName = template.templateName,
                variables = formatVariablesForStorage(variables),
                replyTo = replyTo,
                success = false,
                errorMessage = e.message,
            )

            return false
        }
    }

    private fun formatVariablesForStorage(variables: Map<String, String>): String? {
        if (variables.isEmpty()) {
            return null
        }

        return variables.entries.joinToString(", ") { (key, value) ->
            if (value.length > MAX_VARIABLE_VALUE_LENGTH) {
                "$key: ${value.take(MAX_VARIABLE_VALUE_LENGTH)}..."
            } else {
                "$key: $value"
            }
        }
    }

    private fun saveEmailLog(
        recipient: String,
        subject: String,
        templateName: String,
        variables: String? = null,
        replyTo: String?,
        success: Boolean,
        errorMessage: String? = null,
    ) {
        val emailLog =
            EmailLog(
                recipient = recipient,
                subject = subject,
                templateName = templateName,
                variables = variables,
                replyTo = replyTo,
                status = if (success) EmailStatus.SENT else EmailStatus.FAILED,
                errorMessage = errorMessage,
                sentAt = if (success) Instant.now() else null,
            )

        emailLogRepository.save(emailLog)
    }

    override fun getEmailLogs(pageRequest: PageRequest): PagedResponse<EmailLogResponse> =
        PagedResponse.from(emailLogRepository.findAll(pageRequest)) { log ->
            EmailLogResponse(
                id = requireNotNull(log.id) { "a stored email log has an id" }.toString(),
                recipient = log.recipient,
                subject = log.subject,
                templateName = log.templateName,
                status = log.status.name,
                errorMessage = log.errorMessage,
                createdAt = log.createdAt.toString(),
                sentAt = log.sentAt?.toString(),
            )
        }

    private companion object {
        private const val MAX_VARIABLE_VALUE_LENGTH = 50

        // The address is personal data: it is logged at DEBUG only, and the template names the email at INFO.
        private const val LOG_SENDING_EMAIL = "Sending {} email with subject: {}"
        private const val LOG_SEND_FAILURE = "Failed to send {} email with subject: {}"
        private const val LOG_RECIPIENT = "Recipient of the {} email: {}"
    }
}
