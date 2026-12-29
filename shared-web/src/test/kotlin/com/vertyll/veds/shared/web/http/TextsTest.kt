package com.vertyll.veds.shared.web.http

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TextsTest {
    @Test
    fun `an optional text loses the spaces around it`() {
        assertEquals("Two words", "  Two words \n".trimmedOrNull())
    }

    @Test
    fun `a text of spaces alone is none`() {
        assertNull("  ".trimmedOrNull())
        assertNull(null.trimmedOrNull())
    }
}
