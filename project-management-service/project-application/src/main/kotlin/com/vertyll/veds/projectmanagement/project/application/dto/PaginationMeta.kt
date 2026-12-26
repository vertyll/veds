package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.PageResult

data class PaginationMeta(
    val total: Long,
    val offset: Int,
    val limit: Int,
) {
    companion object {
        fun of(page: PageResult<*>): PaginationMeta =
            PaginationMeta(
                total = page.totalElements,
                offset = page.offset,
                limit = page.limit,
            )
    }
}
