package com.vertyll.veds.shared.web.http

import com.vertyll.veds.shared.web.error.RejectedParameterException
import com.vertyll.veds.shared.web.http.SortQuery.SortedBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class SortQueryTest {
    private enum class Field { NAME, CREATED_AT }

    @Test
    fun `fields are read in their order, each with its direction`() {
        assertEquals(
            listOf(SortedBy(Field.CREATED_AT, descending = true), SortedBy(Field.NAME, descending = false)),
            SortQuery.parse<Field>("-created_at,name"),
        )
    }

    @Test
    fun `no parameter asks for no order`() {
        assertEquals(emptyList(), SortQuery.parse<Field>(null))
        assertEquals(emptyList(), SortQuery.parse<Field>(" "))
    }

    @Test
    fun `an unknown field is refused, and so is one named twice`() {
        assertThrows<RejectedParameterException> { SortQuery.parse<Field>("password") }
        assertThrows<RejectedParameterException> { SortQuery.parse<Field>("name,-name") }
    }
}
