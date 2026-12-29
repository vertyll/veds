package com.vertyll.veds.shared.messaging.kafka

import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import com.vertyll.veds.shared.messaging.kafka.contract.OutboxMessage
import com.vertyll.veds.shared.messaging.kafka.contract.OutboxMessageFactory

internal class TestOutboxMessageFactory : OutboxMessageFactory {
    override fun create(
        topic: String,
        key: String,
        payload: ByteArray,
        context: MessageContext,
    ): OutboxMessage =
        testOutboxMessage(
            eventId = context.eventId,
            topic = topic,
            key = key,
            payload = payload,
            type = context.type,
            subject = context.subject,
            sagaId = context.sagaId,
            flowId = context.flowId,
        )
}
