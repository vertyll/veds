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
                        offset = page.offset,
                        limit = page.limit,
                    ),
            )
    }
}
