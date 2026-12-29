package com.vertyll.veds.shared.web.flow

import com.vertyll.veds.sharedflow.FlowId
import jakarta.servlet.DispatcherType
import org.junit.jupiter.api.Test
import org.slf4j.MDC
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FlowIdFilterTest {
    private val filter = FlowIdFilter()
    private val response = MockHttpServletResponse()
    private var seen: String? = null

    private fun handle(request: MockHttpServletRequest) = filter.doFilter(request, response) { _, _ -> seen = MDC.get(FlowId.LOG_KEY) }

    private fun request(flowId: String? = null) = MockHttpServletRequest().apply { if (flowId != null) addHeader(FlowId.HEADER, flowId) }

    @Test
    fun `logs and returns the id it was given`() {
        handle(request("flow-7"))

        assertEquals("flow-7", seen)
        assertEquals("flow-7", response.getHeader(FlowId.HEADER))
        assertNull(MDC.get(FlowId.LOG_KEY), "the thread goes back to the pool without it")
    }

    @Test
    fun `makes an id where there is none`() {
        handle(request())

        assertNotNull(seen)
        assertEquals(seen, response.getHeader(FlowId.HEADER))
    }

    /** The id goes to the log and to the response, so nothing that could forge a line of either is taken. */
    @Test
    fun `replaces an id it cannot take`() {
        handle(request("a b"))

        assertNotEquals("a b", seen)
        assertNotEquals("a b", response.getHeader(FlowId.HEADER))
    }

    @Test
    fun `an error page is written under the id the request had`() {
        handle(request())
        val first = seen

        handle(request().apply { dispatcherType = DispatcherType.ERROR })

        assertEquals(first, seen)
    }

    @Test
    fun `returns the id of a request that failed`() {
        assertFailsWith<IllegalStateException> { filter.doFilter(request("flow-7"), response) { _, _ -> error("failed") } }

        assertEquals("flow-7", response.getHeader(FlowId.HEADER))
        assertNull(MDC.get(FlowId.LOG_KEY))
    }
}
