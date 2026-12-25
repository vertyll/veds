package com.vertyll.veds.translation.application.dto

import java.time.Instant

data class TranslationKeyDetailsResponse(
    val key: String,
    val sourceService: String,
    val description: String?,
    val locked: Boolean,
    /** One for every language. */
    val translations: List<TranslationValueResponse>,
    val createdAt: Instant,
    val updatedAt: Instant,
)
