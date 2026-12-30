package com.vertyll.veds.sharedpaging

/** Which part of a list to read: where it starts, and how many entries it gives. */
data class PageRequest(
    /** The start of the list, unless a page before gave another place. */
    val from: PageCursor = PageCursor.FIRST,
    /** The most entries to give. */
    val limit: Int,
    /** Whether the reader asks how many entries the whole list has. */
    val counted: Boolean = false,
) {
    init {
        require(limit > 0) { "limit must be > 0" }
    }
}
