package com.vertyll.veds.iam.application.dto

data class PaginationMeta(
    val total: Long,
    val offset: Int,
    val limit: Int,
)
