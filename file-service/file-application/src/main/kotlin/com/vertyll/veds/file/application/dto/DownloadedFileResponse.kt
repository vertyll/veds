package com.vertyll.veds.file.application.dto

import java.util.UUID

/** The file a download ticket opens. */
data class DownloadedFileResponse(
    val id: UUID,
    val originalName: String,
    val contentType: String,
)
