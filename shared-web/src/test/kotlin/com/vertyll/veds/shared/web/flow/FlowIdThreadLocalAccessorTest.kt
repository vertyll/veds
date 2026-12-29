package com.vertyll.veds.shared.web.flow

import com.vertyll.veds.sharedflow.FlowId
import io.micrometer.context.ContextRegistry
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FlowIdThreadLocalAccessorTest {
    private val accessor = FlowIdThreadLocalAccessor()

    @Test
    fun `context propagation finds it by itself`() {
        assertTrue(ContextRegistry.getInstance().threadLocalAccessors.any { it is FlowIdThreadLocalAccessor })
    }

    @Test
    fun `a thread logs under the id while it works on the request, and not after`() {
        accessor.setValue("flow-7")

        assertEquals("flow-7", MDC.get(FlowId.LOG_KEY))
        assertEquals("flow-7", accessor.getValue())

        accessor.setValue()

        assertNull(accessor.getValue())
    }
}
