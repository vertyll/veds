package com.vertyll.veds.file.application.dto

import java.time.Instant

data class UploadTicketResponse(
    val file: ObjectReference,
    val uploadUrl: String,
    val expiresAt: Instant,
    val maxSizeBytes: Long,
)
