package com.vertyll.veds.mail.application.dto

import com.vertyll.veds.mail.domain.model.PageResult

data class PagedResponse<T>(
    val items: List<T>,
    val pagination: PaginationMeta,
) {
    companion object {
        fun <T, R> from(
            page: PageResult<T>,
            transform: (T) -> R,
        ): PagedResponse<R> =
            PagedResponse(
                items = page.content.map(transform),
                pagination =
                    PaginationMeta(
                        total = page.totalElements,
                        page = page.page,
                        pageSize = page.size,
                        totalPages = page.totalPages,
                        hasMore = page.page + 1 < page.totalPages,
                    ),
            )
    }
}
