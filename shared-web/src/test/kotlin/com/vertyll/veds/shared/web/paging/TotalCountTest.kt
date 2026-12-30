package com.vertyll.veds.shared.web.paging

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals

class TotalCountTest {
    @ParameterizedTest
    @CsvSource(
        "return=total-count, true",
        "'respond-async, return=\"total-count\"; wait=5', true",
        "return=minimal, false",
        ", false",
    )
    fun `the total is asked for by a preference of the request`(
        preferences: String?,
        asked: Boolean,
    ) {
        assertEquals(asked, TotalCount.isAskedForBy(preferences))
    }
}
