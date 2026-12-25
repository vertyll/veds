package com.vertyll.veds.mail.infrastructure.web.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class SendEmailRequest(
    @field:NotBlank(message = "validation.mail.recipientEmailRequired")
    @field:Email(message = "validation.iam.emailInvalid")
    val to: String,
    @field:NotBlank(message = "validation.mail.templateNameRequired")
    val templateName: String,
    val variables: Map<String, String> = emptyMap(),
    val replyTo: String? = null,
)
