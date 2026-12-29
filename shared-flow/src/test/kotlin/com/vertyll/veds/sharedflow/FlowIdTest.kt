package com.vertyll.veds.sharedflow

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class FlowIdTest {
    @AfterEach
    fun leave() {
        FlowId.leave()
    }

    @Test
    fun `goes on with the id it was given`() {
        val longest = "x".repeat(FlowId.MAX_LENGTH)
        for (received in listOf("5d3f8a52-0c1e-4f7b-9a64-2b8e7c1d9f03", "GKY7oDhpSiKY_gAAAABZ_A", "a/b+c==", longest)) {
            assertEquals(received, FlowId.of(received))
        }
    }

    /** The id is written to the log, where a line break would forge a line. */
    @Test
    fun `replaces an id that is missing, too long or holds another character`() {
        for (received in listOf(null, "", "x".repeat(FlowId.MAX_LENGTH + 1), "a b", "a\nINFO forged", "ł")) {
            assertNotEquals(received, FlowId.of(received))
        }
    }

    @Test
    fun `makes a different id each time`() {
        assertNotEquals(FlowId.of(null), FlowId.of(null))
    }

    @Test
    fun `is in the logging context only while the work runs`() {
        FlowId.within("flow-1") {
            assertEquals("flow-1", MDC.get(FlowId.LOG_KEY))
            assertEquals("flow-1", FlowId.current())
        }

        assertNull(MDC.get(FlowId.LOG_KEY))
    }

    @Test
    fun `leaves the logging context when the work fails`() {
        assertFailsWith<IllegalStateException> { FlowId.within("flow-1") { error("failed") } }

        assertNull(MDC.get(FlowId.LOG_KEY))
    }
}
