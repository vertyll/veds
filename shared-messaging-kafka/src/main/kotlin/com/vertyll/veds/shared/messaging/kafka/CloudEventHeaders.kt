package com.vertyll.veds.shared.messaging.kafka

/** The Kafka headers that carry the attributes of CloudEvents 1.0, in binary content mode. */
object CloudEventHeaders {
    /** The version of the CloudEvents specification the attributes follow. */
    const val SPEC_VERSION: String = "ce_specversion"

    /** The message's own id; a message sent again keeps it. */
    const val ID: String = "ce_id"

    /** The service that published the message, such as `/iam-service`. */
    const val SOURCE: String = "ce_source"

    /** What the message is, such as `com.vertyll.veds.task.created`. */
    const val TYPE: String = "ce_type"

    /** When it happened, in UTC. */
    const val TIME: String = "ce_time"

    /** The id of the aggregate the message is about. */
    const val SUBJECT: String = "ce_subject"

    /** The saga the message belongs to; absent outside a saga. */
    const val CORRELATION_ID: String = "ce_correlationid"

    /** The flow id of the request that caused the message, which the consumer logs under and passes on. */
    const val FLOW_ID: String = "ce_flowid"

    /** The media type of the payload. */
    const val CONTENT_TYPE: String = "content-type"
}
