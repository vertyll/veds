package com.vertyll.veds.translation.application.dto

import java.time.Instant

/** What a key says in one language; the text is empty where there is none yet. */
data class TranslationValueResponse(
    val language: String,
    val text: String,
    val defaultText: String,
    /** Whether an administrator has worded it differently from the default. */
    val customized: Boolean,
    /** The default it was written against, once there is another; it may have been empty. */
    val overriddenDefault: String?,
    val updatedAt: Instant?,
    val version: Long?,
)
