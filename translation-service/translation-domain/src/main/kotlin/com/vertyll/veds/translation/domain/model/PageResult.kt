package com.vertyll.veds.translation.domain.model

data class PageResult<T>(
    val content: List<T>,
    val offset: Int,
    val limit: Int,
    val totalElements: Long,
) {
    fun <R> map(transform: (T) -> R): PageResult<R> = PageResult(content.map(transform), offset, limit, totalElements)
}
