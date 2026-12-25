package com.vertyll.veds.translation.application.dto

import java.time.Instant

data class TranslationValueResponse(
    val language: String,
    val defaultValue: String?,
    val overrideValue: String?,
    val effectiveValue: String?,
    val isOverridden: Boolean,
    /** The default the override was written against. */
    val overriddenDefault: String?,
    /** Whether the default has changed since. */
    val isOutdated: Boolean,
    val updatedAt: Instant,
    val version: Long?,
)
