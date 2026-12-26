package com.vertyll.veds.mail.application.dto

data class PaginationMeta(
    val total: Long,
    val offset: Int,
    val limit: Int,
)
