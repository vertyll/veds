package com.vertyll.veds.translation.application.dto

/** What is wrong with a row of a spreadsheet; without a language, it concerns the whole row. */
data class RejectedTranslationResponse(
    val row: Int,
    val key: String,
    val language: String?,
    val code: String,
    val params: Map<String, Any>,
)
