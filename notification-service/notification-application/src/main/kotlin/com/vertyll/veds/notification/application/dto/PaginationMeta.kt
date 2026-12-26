package com.vertyll.veds.notification.application.dto

data class PaginationMeta(
    val total: Long,
    val offset: Int,
    val limit: Int,
)
