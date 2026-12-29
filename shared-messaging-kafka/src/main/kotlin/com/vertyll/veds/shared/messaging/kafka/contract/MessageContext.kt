package com.vertyll.veds.shared.messaging.kafka.contract

import com.vertyll.veds.shared.messaging.event.Events
import com.vertyll.veds.sharedflow.FlowId

/**
 * What a message says about itself beside its payload, as the attributes of CloudEvents its producer
 * decides. The outbox keeps them with the payload, and the processor sends them as Kafka headers.
 */
data class MessageContext(
    /** What happened, or what is asked for, under a reverse domain name, such as `com.vertyll.veds.task.created`. */
    val type: String,
    /** The id of the aggregate the message is about. */
    val subject: String,
    /** The saga the message belongs to, sent as its correlation id; `null` outside a saga. */
    val sagaId: String? = null,
    /** The message's own id, by which a consumer knows a repeated delivery. */
    val eventId: String = Events.newId(),
    /** The flow id of the request that caused the message, kept because the request is over when the message is sent. */
    val flowId: String = FlowId.current(),
)
