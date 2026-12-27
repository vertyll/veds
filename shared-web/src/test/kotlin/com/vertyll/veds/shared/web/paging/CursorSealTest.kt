package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.mock.web.MockHttpServletRequest
import java.time.Instant
import java.time.LocalDate
import java.util.Base64
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class CursorSealTest {
    private val seal = CursorSeal(properties(keyBytes = 32))

    @Test
    fun `opens what it sealed`() {
        assertEquals(CURSOR, seal.open(seal.seal(CURSOR, people("sea")), people("sea")))
        assertEquals(PageCursor.LAST, seal.open(seal.seal(PageCursor.LAST, people("sea")), people("sea")))
    }

    @Test
    fun `does not show what is inside`() {
        val text = Base64.getUrlDecoder().decode(seal.seal(CURSOR, people("sea"))).decodeToString()

        assertFalse("Żółć" in text || "2026" in text)
    }

    @Test
    fun `refuses a cursor of another list`() {
        val text = seal.seal(CURSOR, people("sea"))

        assertThrows<IllegalArgumentException> { seal.open(text, people("mountains")) }
        assertThrows<IllegalArgumentException> { seal.open(text, MockHttpServletRequest("GET", "/others")) }
    }

    @Test
    fun `the page may have another size`() {
        assertEquals(CURSOR, seal.open(seal.seal(CURSOR, people("sea", limit = 20)), people("sea", limit = 50)))
    }

    @ParameterizedTest
    @ValueSource(strings = ["42", "MjAyNi0xMi0yNFQxMDoxNTozMFp8NDI", "not base64!"])
    fun `refuses what is not a cursor`(text: String) {
        assertThrows<IllegalArgumentException> { seal.open(text, people("sea")) }
    }

    @Test
    fun `needs a key of the right length`() {
        assertThrows<IllegalArgumentException> { CursorSeal(properties(keyBytes = 16)) }
    }

    @Test
    fun `refuses a value it cannot read back`() {
        assertThrows<IllegalArgumentException> { seal.seal(PageCursor.after(mapOf("verified" to true)), people("sea")) }
    }

    @Test
    fun `the key reaches no log`() {
        assertFalse("AAAA" in properties(keyBytes = 32).toString())
    }

    private fun people(
        search: String,
        limit: Int = 20,
    ) = MockHttpServletRequest("GET", "/people").apply {
        setParameter("q", search)
        setParameter("limit", limit.toString())
    }

    private fun properties(keyBytes: Int) =
        PagingProperties(cursorKey = Base64.getEncoder().encodeToString(ByteArray(keyBytes)), publicUrl = "https://api.example")

    private companion object {
        val CURSOR =
            PageCursor.before(
                mapOf(
                    "name" to "Żółć",
                    "createdAt" to Instant.parse("2026-12-24T10:15:30.123456Z"),
                    "dueDate" to LocalDate.of(2026, 12, 24),
                    "number" to 7,
                    "size" to 8L,
                    "id" to UUID.fromString("0b9f6c1e-3f55-4a35-9d5c-0f1f6f0f7a11"),
                ),
            )
    }
}
