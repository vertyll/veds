package com.vertyll.veds.shared.messaging.kafka

import com.vertyll.veds.sharedflow.FlowId
import org.apache.kafka.clients.consumer.Consumer
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.slf4j.MDC
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class FlowIdRecordInterceptorTest {
    private val interceptor = FlowIdRecordInterceptor()

    @Suppress("UNCHECKED_CAST")
    private val consumer = mock(Consumer::class.java) as Consumer<String, ByteArray>

    private fun message() = ConsumerRecord("order-placed", 0, 0L, "order-1", byteArrayOf(1))

    @AfterEach
    fun leave() {
        FlowId.leave()
    }

    @Test
    fun `a listener works under the flow id of its message`() {
        val message = message().apply { headers().add(CloudEventHeaders.FLOW_ID, "flow-7".toByteArray()) }

        interceptor.intercept(message, consumer)

        assertEquals("flow-7", FlowId.current())
    }

    @Test
    fun `a message without a flow id begins a flow of its own`() {
        interceptor.intercept(message(), consumer)

        assertNotNull(MDC.get(FlowId.LOG_KEY))
    }

    @Test
    fun `the next message does not inherit the id`() {
        interceptor.intercept(message(), consumer)
        interceptor.afterRecord(message(), consumer)

        assertNull(MDC.get(FlowId.LOG_KEY))
    }
}
