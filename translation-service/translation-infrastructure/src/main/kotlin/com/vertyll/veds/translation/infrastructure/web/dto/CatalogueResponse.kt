package com.vertyll.veds.translation.infrastructure.web.dto

/** The texts of one language by their keys; their version travels in the `ETag`. */
internal data class CatalogueResponse(
    val language: String,
    val entries: Map<String, String>,
)
