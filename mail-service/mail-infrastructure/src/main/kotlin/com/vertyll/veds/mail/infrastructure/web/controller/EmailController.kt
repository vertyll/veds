package com.vertyll.veds.mail.infrastructure.web.controller

import com.vertyll.veds.mail.application.dto.EmailLogResponse
import com.vertyll.veds.mail.application.port.inbound.EmailBatchUseCase
import com.vertyll.veds.mail.application.port.inbound.EmailUseCase
import com.vertyll.veds.mail.domain.error.MailError
import com.vertyll.veds.mail.domain.model.EmailTemplate
import com.vertyll.veds.mail.infrastructure.web.dto.BatchItem
import com.vertyll.veds.mail.infrastructure.web.dto.BatchResponse
import com.vertyll.veds.mail.infrastructure.web.dto.SendBatchEmailRequest
import com.vertyll.veds.mail.infrastructure.web.dto.SendEmailRequest
import com.vertyll.veds.shared.web.paging.PageQuery
import com.vertyll.veds.shared.web.paging.PagedResponse
import com.vertyll.veds.shared.web.paging.TotalCount
import com.vertyll.veds.sharederror.ApiException
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "Mail", description = "Sending messages, and the log of those sent")
@RequestMapping("/mail")
internal class EmailController(
    private val emailService: EmailUseCase,
    private val emailBatchService: EmailBatchUseCase,
) {
    @GetMapping("/logs")
    @Operation(summary = "Get the log of the messages by pages")
    @PreAuthorize("@authz.has('MAIL_LOGS_VIEW')")
    fun getEmailLogs(
        @Valid @ParameterObject page: PageQuery,
        @RequestHeader(TotalCount.PREFER, required = false) prefer: String?,
    ): ResponseEntity<PagedResponse<EmailLogResponse>> {
        val logs = emailService.getEmailLogs(page.toPageRequest(prefer))
        return ResponseEntity.ok(PagedResponse.of(logs))
    }

    @PostMapping("/messages")
    @Operation(summary = "Send a message")
    @PreAuthorize("@authz.has('MAIL_SEND')")
    @ApiResponse(responseCode = "204", description = "No Content")
    @ApiResponse(responseCode = "502", description = "The mail server did not take the message.")
    fun sendEmail(
        @Valid @RequestBody
        request: SendEmailRequest,
    ): ResponseEntity<Void> {
        val template =
            EmailTemplate.fromTemplateName(request.templateName)
                ?: throw ApiException(MailError.TEMPLATE_UNKNOWN, mapOf("templateName" to request.templateName))

        val sent =
            emailService.sendEmail(
                to = request.to,
                template = template,
                variables = request.variables,
                replyTo = request.replyTo,
            )

        if (!sent) throw ApiException(MailError.DELIVERY_FAILED)

        return ResponseEntity.noContent().build()
    }

    @PostMapping("/message-batches")
    @Operation(summary = "Send a message to many people")
    @PreAuthorize("@authz.has('MAIL_SEND')")
    @ApiResponse(responseCode = "207", description = "Multi-Status", useReturnTypeSchema = true)
    fun sendBatchEmail(
        @Valid @RequestBody
        request: SendBatchEmailRequest,
    ): ResponseEntity<BatchResponse> {
        val template =
            EmailTemplate.fromTemplateName(request.templateName)
                ?: throw ApiException(MailError.TEMPLATE_UNKNOWN, mapOf("templateName" to request.templateName))

        val results =
            emailBatchService.processEmailBatch(
                recipients = request.recipients,
                template = template,
                commonVariables = request.commonVariables,
                specificVariables = request.specificVariables,
                replyTo = request.replyTo,
            )

        return ResponseEntity.status(HttpStatus.MULTI_STATUS).body(
            BatchResponse(results.map { (recipient, sent) -> if (sent) BatchItem.sent(recipient) else BatchItem.failed(recipient) }),
        )
    }
}
