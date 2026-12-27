package com.vertyll.veds.sharedpaging

/**
 * A place in a list a page starts from: the values the list is sorted by of the entry next to it, none at either end
 * of the list, and which way the page goes from there.
 */
data class PageCursor(
    /** The values, by the names of the fields; together they belong to one entry only. */
    val keys: Map<String, Any>,
    /** Whether the page ends before that place rather than starting after it. */
    val backward: Boolean,
) {
    /** The places a page starts from. */
    companion object {
        /** The start of the list. */
        val FIRST = PageCursor(keys = emptyMap(), backward = false)

        /** The end of the list, for its last page. */
        val LAST = PageCursor(keys = emptyMap(), backward = true)

        /** The page that starts right after the entry with these values. */
        fun after(keys: Map<String, Any>): PageCursor = PageCursor(keys, backward = false)

        /** The page that ends right before the entry with these values. */
        fun before(keys: Map<String, Any>): PageCursor = PageCursor(keys, backward = true)
    }
}
