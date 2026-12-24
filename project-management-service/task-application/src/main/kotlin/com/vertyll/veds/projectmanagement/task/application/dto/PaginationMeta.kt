package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.PageResult

data class PaginationMeta(
    val total: Long,
    val page: Int,
    val pageSize: Int,
    val totalPages: Int,
    val hasMore: Boolean,
) {
    companion object {
        fun of(page: PageResult<*>): PaginationMeta =
            PaginationMeta(
                total = page.totalElements,
                page = page.page,
                pageSize = page.size,
                totalPages = page.totalPages,
                hasMore = page.page + 1 < page.totalPages,
            )
    }
}
