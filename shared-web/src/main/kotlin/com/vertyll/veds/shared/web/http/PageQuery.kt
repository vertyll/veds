package com.vertyll.veds.shared.web.http

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

/**
 * Which part of a list a request asks for: `?offset=` says how many entries to skip and
 * `?limit=` how many to give.
 */
data class PageQuery(
    /** How many entries to skip. */
    @field:Min(value = 0, message = INVALID_VALUE)
    val offset: Int = 0,
    /** How many entries to give, up to [MAX_LIMIT]. */
    @field:Min(value = 1, message = INVALID_VALUE)
    @field:Max(value = MAX_LIMIT, message = INVALID_VALUE)
    val limit: Int = DEFAULT_LIMIT,
) {
    /** What a list gives at once. */
    companion object {
        /** What a request that names no limit gets. */
        const val DEFAULT_LIMIT: Int = 20

        /** The most a request may ask for. */
        const val MAX_LIMIT: Long = 100
        private const val INVALID_VALUE = "common.invalidValue"
    }
}
