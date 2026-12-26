package com.vertyll.veds.shared.messaging.kafka.contract

/**
 * Persistence-agnostic factory that produces a new [OutboxMessage] instance
 * matching the storage backend in use (JPA entity, Mongo document,
 * Cassandra row, …).
 */
@Suppress("kotlin:S6517")
interface OutboxMessageFactory {
    /**
     * Builds a new outbox message in [OutboxStatus.PENDING].
     *
     * @param topic Kafka destination topic.
     * @param key Kafka record key (partitioning).
     * @param payload Pre-serialized record value.
     * @param context What the message says about itself beside its payload.
     */
    fun create(
        topic: String,
        key: String,
        payload: ByteArray,
        context: MessageContext,
    ): OutboxMessage
}
