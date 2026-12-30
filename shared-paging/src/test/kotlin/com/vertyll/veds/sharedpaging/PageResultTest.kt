package com.vertyll.veds.sharedpaging

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val ID = "id"

class PageResultTest {
    @Test
    fun `follows the list to its end and back`() {
        val first = read(PageCursor.FIRST)
        val second = read(assertNotNull(first.next))
        val third = read(assertNotNull(second.next))

        assertEquals(listOf(1, 2, 3), first.content)
        assertNull(first.prev)
        assertEquals(listOf(4, 5, 6), second.content)
        assertEquals(listOf(7), third.content)
        assertNull(third.next)
        assertEquals(second.content, read(assertNotNull(third.prev)).content)
        assertEquals(first.content, read(assertNotNull(second.prev)).content)
        assertEquals(7, third.totalElements)
    }

    @Test
    fun `the last page holds what is left after the full ones`() {
        val last = read(PageCursor.LAST)

        assertEquals(listOf(7), last.content)
        assertNull(last.next)
        assertEquals(listOf(4, 5, 6), read(assertNotNull(last.prev)).content)
        assertEquals(listOf(4, 5, 6), read(PageCursor.LAST, list = (1..6).toList()).content)
    }

    @Test
    fun `a page before with too few entries is the first page`() {
        val page = read(PageCursor.before(mapOf(ID to 3)))

        assertEquals(listOf(1, 2, 3), page.content)
        assertEquals(PageCursor.FIRST, page.self)
        assertNull(page.prev)
    }

    @Test
    fun `a page after the end leads back to the last one`() {
        val page = read(PageCursor.after(mapOf(ID to 9)))

        assertEquals(emptyList(), page.content)
        assertEquals(PageCursor.LAST, page.prev)
        assertNull(page.next)
    }

    @Test
    fun `an empty list has one page`() {
        for (from in listOf(PageCursor.FIRST, PageCursor.LAST)) {
            val page = read(from, list = emptyList())

            assertEquals(emptyList(), page.content)
            assertNull(page.prev)
            assertNull(page.next)
        }
    }

    @Test
    fun `keeps its place when its entries take another form`() {
        val page = read(PageCursor.after(mapOf(ID to 3)))

        assertEquals(page.copy(content = emptyList()).next, page.map(Int::toString).next)
        assertEquals(listOf("4", "5", "6"), page.map(Int::toString).content)
    }

    @Test
    fun `a page holds one entry at the least`() {
        assertThrows<IllegalArgumentException> { PageRequest(limit = 0) }
    }

    @Test
    fun `the entries are counted only for who asks, or to find the last page`() {
        var counts = 0
        val count = {
            counts++
            7L
        }
        val keysOf = { entry: Int -> mapOf<String, Any>(ID to entry) }

        val first = PageResult.read(PageRequest(PageCursor.FIRST, limit = 3), count, keysOf) { _, limit -> (1..7).take(limit) }
        assertEquals(null, first.totalElements)
        assertEquals(0, counts)

        val last = PageResult.read(PageRequest(PageCursor.LAST, limit = 3), count, keysOf) { _, limit -> (1..7).toList().takeLast(limit) }
        assertEquals(null, last.totalElements)
        assertEquals(listOf(7), last.content)
        assertEquals(1, counts)
    }

    private fun read(
        from: PageCursor,
        list: List<Int> = (1..7).toList(),
    ): PageResult<Int> =
        PageResult.read(PageRequest(from, limit = 3, counted = true), { list.size.toLong() }, { mapOf(ID to it) }) { place, limit ->
            val key = place.keys[ID] as Int?
            if (place.backward) {
                list.filter { key == null || it < key }.takeLast(limit)
            } else {
                list.filter { key == null || it > key }.take(limit)
            }
        }
}
