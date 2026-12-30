package com.vertyll.veds.sharedpaging

/** One page of a list, and where the pages around it start. */
data class PageResult<T>(
    /** The entries of the page, in the order of the list. */
    val content: List<T>,
    /** How many entries the whole list has, none when the request does not ask for it. */
    val totalElements: Long?,
    /** Where this page starts. */
    val self: PageCursor = PageCursor.FIRST,
    /** Where the page before it starts, none when this is the first. */
    val prev: PageCursor? = null,
    /** Where the page after it starts, none when this is the last. */
    val next: PageCursor? = null,
) {
    /** The same page with its entries in another form. */
    fun <R> map(transform: (T) -> R): PageResult<R> = PageResult(content.map(transform), totalElements, self, prev, next)

    /** Reads a page. */
    companion object {
        /**
         * Reads a page of a list.
         *
         * @param T what the list holds
         * @param request where the page starts, and how many entries it gives
         * @param count counts the entries of the whole list; asked only when it has to be, as that reads all of them
         * @param keysOf the values of the fields the list is sorted by, which together belong to one entry only
         * @param fetch reads the entries nearest to a place in the list, so many at the most, in the order of the list
         */
        fun <T> read(
            request: PageRequest,
            count: () -> Long,
            keysOf: (T) -> Map<String, Any>,
            fetch: (from: PageCursor, limit: Int) -> List<T>,
        ): PageResult<T> =
            if (request.from.backward) {
                backward(request, count, keysOf, fetch)
            } else {
                forward(request, count, keysOf, fetch)
            }

        private fun <T> forward(
            request: PageRequest,
            count: () -> Long,
            keysOf: (T) -> Map<String, Any>,
            fetch: (PageCursor, Int) -> List<T>,
        ): PageResult<T> {
            // One more than the page holds says whether the list goes on.
            val found = fetch(request.from, request.limit + 1)
            val page = found.take(request.limit)
            return PageResult(
                content = page,
                totalElements = if (request.counted) count() else null,
                self = request.from,
                prev =
                    when {
                        request.from == PageCursor.FIRST -> null

                        // All the entries after that place may be gone by now; the page before is then the last there is.
                        page.isEmpty() -> PageCursor.LAST

                        else -> PageCursor.before(keysOf(page.first()))
                    },
                next = if (found.size > page.size) PageCursor.after(keysOf(page.last())) else null,
            )
        }

        private fun <T> backward(
            request: PageRequest,
            count: () -> Long,
            keysOf: (T) -> Map<String, Any>,
            fetch: (PageCursor, Int) -> List<T>,
        ): PageResult<T> {
            val isLast = request.from == PageCursor.LAST
            val total = if (isLast || request.counted) count() else null
            val limit = if (isLast && total != null) entriesOnTheLastPage(total, request.limit) else request.limit
            val found = fetch(request.from, limit + 1)
            val page = found.takeLast(limit)
            if (page.size < limit && !isLast) {
                // Fewer than fit are left before the entry, so the page is filled from the start of the list.
                return forward(PageRequest(limit = limit, counted = request.counted), count, keysOf, fetch)
            }
            return PageResult(
                content = page,
                totalElements = total.takeIf { request.counted },
                self = request.from,
                prev = if (found.size > page.size) PageCursor.before(keysOf(page.first())) else null,
                next = if (isLast) null else PageCursor.after(keysOf(page.last())),
            )
        }

        private fun entriesOnTheLastPage(
            total: Long,
            limit: Int,
        ): Int = (total % limit).toInt().let { if (it == 0) limit else it }
    }
}
