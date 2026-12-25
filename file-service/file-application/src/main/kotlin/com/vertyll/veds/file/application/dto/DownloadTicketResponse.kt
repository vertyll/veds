package com.vertyll.veds.file.application.dto

import java.time.Instant

data class DownloadTicketResponse(
    val file: DownloadedFileResponse,
    val downloadUrl: String,
    val expiresAt: Instant,
)
