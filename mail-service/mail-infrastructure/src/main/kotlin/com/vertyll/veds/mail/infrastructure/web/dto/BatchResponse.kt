package com.vertyll.veds.mail.infrastructure.web.dto

/** What became of each resource of a request that takes many, as some may fail while others succeed. */
data class BatchResponse(
    val items: List<BatchItem>,
)
