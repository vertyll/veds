package com.vertyll.veds.shared.web.openapi

import io.swagger.v3.core.converter.AnnotatedType
import io.swagger.v3.core.converter.ModelConverters
import io.swagger.v3.oas.models.media.Schema
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OpenEnumerationConverterTest {
    private enum class Kind { TASK, BUG }

    private enum class State { OPEN, DONE }

    private data class Task(
        val kind: Kind,
        val kinds: Set<Kind>,
        val state: State,
    )

    private val properties: Map<String, Schema<*>> =
        ModelConverters(true)
            .apply { addConverter(OpenEnumerationConverter(listOf(OpenEnumerations(Kind::class)))) }
            .resolveAsResolvedSchema(AnnotatedType(Task::class.java))
            .schema.properties

    @Test
    fun `an open enumeration lists its values as examples and says there may be more`() {
        for (kind in listOf(properties.getValue("kind"), properties.getValue("kinds").items)) {
            assertNull(kind.enum)
            assertEquals(listOf("TASK", "BUG"), kind.examples)
            assertEquals("Extensible enum.", kind.description)
        }
    }

    @Test
    fun `any other enumeration stays closed`() {
        val state = properties.getValue("state")

        assertEquals(listOf("OPEN", "DONE"), state.enum)
        assertNull(state.examples)
    }
}
