package com.vertyll.veds.shared.web.paging

import com.fasterxml.jackson.annotation.JsonInclude
import com.vertyll.veds.sharedpaging.PageCursor
import com.vertyll.veds.sharedpaging.PageResult
import io.swagger.v3.oas.annotations.media.Schema

/** One page of a list, with the addresses of the pages around it, which [CursorWriter] writes. */
@JsonInclude(JsonInclude.Include.NON_NULL)
data class PagedResponse<T>(
    /** The entries of the page. */
    val items: List<T>,
    /** How many entries the whole list has, for who asks for it with [TotalCount.PREFER]. */
    val total: Long?,
    /** This page. */
    @field:Schema(implementation = String::class, format = "uri")
    val self: PageCursor,
    /** The first page. */
    @field:Schema(implementation = String::class, format = "uri")
    val first: PageCursor,
    /** The page before, absent on the first one. */
    @field:Schema(implementation = String::class, format = "uri")
    val prev: PageCursor?,
    /** The page after, absent on the last one. */
    @field:Schema(implementation = String::class, format = "uri")
    val next: PageCursor?,
    /** The last page. */
    @field:Schema(implementation = String::class, format = "uri")
    val last: PageCursor,
) {
    /** Makes the answer. */
    companion object {
        /** The answer that gives [page]. */
        fun <T> of(page: PageResult<T>): PagedResponse<T> =
            PagedResponse(
                items = page.content,
                total = page.totalElements,
                self = page.self,
                first = PageCursor.FIRST,
                prev = page.prev,
                next = page.next,
                last = PageCursor.LAST,
            )
    }
}
