package com.vertyll.veds.mail.application.dto

data class EmailLogResponse(
    val id: String,
    val recipient: String,
    val subject: String,
    val templateName: String,
    val status: String,
    val errorMessage: String?,
    val createdAt: String,
    val sentAt: String?,
)
