package com.vertyll.veds.shared.messaging.kafka

import com.vertyll.veds.sharedflow.FlowId
import org.apache.kafka.clients.consumer.Consumer
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.kafka.listener.RecordInterceptor

/**
 * Has a listener work under the flow id of its message, so that what it logs, publishes and calls
 * goes on under the id of the request that began it. A message without one begins a flow of its own.
 */
internal class FlowIdRecordInterceptor : RecordInterceptor<String, ByteArray> {
    override fun intercept(
        record: ConsumerRecord<String, ByteArray>,
        consumer: Consumer<String, ByteArray>,
    ): ConsumerRecord<String, ByteArray> {
        FlowId.enter(
            FlowId.of(
                record
                    .headers()
                    .lastHeader(CloudEventHeaders.FLOW_ID)
                    ?.value()
                    ?.decodeToString(),
            ),
        )
        return record
    }

    /** Called once the message was handled, or its failure was. */
    override fun afterRecord(
        record: ConsumerRecord<String, ByteArray>,
        consumer: Consumer<String, ByteArray>,
    ) {
        FlowId.leave()
    }
}
