package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import com.vertyll.veds.sharedpaging.PageRequest
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

/**
 * Which part of a list a request asks for: `?cursor=` says where it starts, as a link of a page before gave it, and
 * `?limit=` how many entries to give.
 */
data class PageQuery(
    /** Where the page starts, the start of the list when there is none. */
    @field:Schema(implementation = String::class, description = "Where the page starts, from a link of another page")
    val cursor: PageCursor? = null,
    /** How many entries to give, up to [MAX_LIMIT]. */
    @field:Min(value = 1, message = INVALID_VALUE)
    @field:Max(value = MAX_LIMIT, message = INVALID_VALUE)
    val limit: Int = DEFAULT_LIMIT,
) {
    /** The page to read; [prefer], the header [TotalCount.PREFER], says whether to count the whole list. */
    fun toPageRequest(prefer: String?): PageRequest =
        PageRequest(from = cursor ?: PageCursor.FIRST, limit = limit, counted = TotalCount.isAskedForBy(prefer))

    /** What a list gives at once. */
    companion object {
        /** What a request that names no limit gets. */
        const val DEFAULT_LIMIT: Int = 20

        /** The most a request may ask for. */
        const val MAX_LIMIT: Long = 100
        private const val INVALID_VALUE = "common.invalidValue"
    }
}
