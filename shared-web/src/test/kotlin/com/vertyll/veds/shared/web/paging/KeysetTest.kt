package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class KeysetTest {
    private val keyset =
        Keyset(
            Keyset.Field(name = "createdAt", expression = "e.createdAt", descending = true),
            Keyset.Field(name = "id", expression = "e.id"),
        )
    private val keys = mapOf("createdAt" to "2026", "id" to 7)

    @Test
    fun `goes on after an entry`() {
        val place = PageCursor.after(keys)

        assertEquals(
            "((e.createdAt < :key_createdAt) OR (e.createdAt = :key_createdAt AND e.id > :key_id))",
            keyset.isBeyond(place),
        )
        assertEquals("e.createdAt DESC, e.id ASC", keyset.orderFrom(place))
    }

    @Test
    fun `goes back from an entry the other way round`() {
        val place = PageCursor.before(keys)

        assertEquals(
            "((e.createdAt > :key_createdAt) OR (e.createdAt = :key_createdAt AND e.id < :key_id))",
            keyset.isBeyond(place),
        )
        assertEquals("e.createdAt ASC, e.id DESC", keyset.orderFrom(place))
    }

    @Test
    fun `leaves every entry at the ends of the list`() {
        assertEquals("1 = 1", keyset.isBeyond(PageCursor.FIRST))
        assertEquals("1 = 1", keyset.isBeyond(PageCursor.LAST))
    }

    @Test
    fun `takes the keys from the end of a row`() {
        assertEquals("e.createdAt, e.id", keyset.columns)
        assertEquals(keys, keyset.keysOf(arrayOf<Any?>("a name", null, "2026", 7)))
        assertThrows<IllegalStateException> { keyset.keysOf(arrayOf<Any?>("a name", null, 7)) }
    }
}
