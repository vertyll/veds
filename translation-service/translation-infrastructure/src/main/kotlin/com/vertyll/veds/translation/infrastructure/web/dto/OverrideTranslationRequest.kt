package com.vertyll.veds.translation.infrastructure.web.dto

import jakarta.validation.constraints.NotBlank

data class OverrideTranslationRequest(
    @field:NotBlank(message = "validation.translation.valueRequired")
    val value: String = "",
)
