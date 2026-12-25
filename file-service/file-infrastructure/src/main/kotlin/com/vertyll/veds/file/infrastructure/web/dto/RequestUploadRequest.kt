package com.vertyll.veds.file.infrastructure.web.dto

import com.vertyll.veds.file.application.command.RequestUploadCommand
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive

data class RequestUploadRequest(
    @field:NotBlank(message = "validation.file.nameRequired")
    val originalName: String = "",
    @field:NotBlank(message = "validation.file.contentTypeRequired")
    val contentType: String = "",
    @field:Positive(message = "validation.file.sizePositive")
    val declaredSizeBytes: Long = 0,
    val scope: FileScopeRequest = FileScopeRequest(),
) {
    fun toCommand(): RequestUploadCommand =
        RequestUploadCommand(
            originalName = originalName,
            contentType = contentType,
            declaredSizeBytes = declaredSizeBytes,
            scope = scope.type,
            scopeId = scope.id,
        )
}
