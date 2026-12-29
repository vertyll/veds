package com.vertyll.veds.shared.messaging.kafka

import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import com.vertyll.veds.shared.messaging.kafka.contract.OutboxMessage
import com.vertyll.veds.shared.messaging.kafka.contract.OutboxMessageFactory
import com.vertyll.veds.shared.messaging.kafka.contract.OutboxRepositoryPort
import com.vertyll.veds.sharedflow.FlowId
import org.apache.kafka.clients.producer.ProducerRecord
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.scheduling.annotation.SchedulingConfigurer
import org.springframework.scheduling.config.ScheduledTaskRegistrar
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Reusable Kafka outbox processor implementing the **transactional outbox**
 * pattern (Richardson, *Microservices Patterns*, ch. 3).
 *
 * Dispatch is a **two-phase** flow that decouples broker IO from the
 * caller's business transaction and prevents the same row from being
 * published twice by concurrent poller instances:
 *  1. **Claim** ([OutboxDispatchTx.claimBatch]) — `SELECT … FOR UPDATE SKIP
 *     LOCKED` + transition rows to `PROCESSING` in a short transaction.
 *  2. **Publish** ([pollAndDispatch]) — broker network IO outside any DB
 *     transaction. Status transitions on success/failure happen in fresh
 *     `REQUIRES_NEW` transactions via [OutboxDispatchTx] so the broker call
 *     never holds a DB connection.
 *
 * The transactional helpers live in a separate bean ([OutboxDispatchTx]) so
 * the calls go through Spring's AOP proxy and actually open the requested
 * transaction (self-invocation on `this` would bypass the proxy).
 *
 * Order is kept per key: the claim skips a row while an older row with the
 * same topic and key is in flight or waiting for a retry, and once a send in
 * a batch fails, the rest of that batch's rows with the same topic and key go
 * back to `PENDING` unsent, without counting an attempt. A consumer therefore
 * never sees event N+1 of an aggregate before event N.
 *
 * Depends only on persistence-agnostic ports ([OutboxRepositoryPort] and
 * [OutboxMessageFactory]) so the outbox can be backed by any storage
 * technology.
 */
@Service
class KafkaOutboxProcessor(
    private val outboxRepository: OutboxRepositoryPort,
    private val outboxMessageFactory: OutboxMessageFactory,
    private val kafkaTemplate: KafkaTemplate<String, ByteArray>,
    private val properties: KafkaOutboxProperties,
    private val dispatchTx: OutboxDispatchTx,
    @param:Value("/\${spring.application.name}") private val source: String,
) : SchedulingConfigurer {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Schedules [pollAndDispatch] with a fixed delay of
     * [KafkaOutboxProperties.pollInterval] (`application.outbox.poll-interval`,
     * default `5s`) between the end of one poll and the start of the next.
     */
    override fun configureTasks(taskRegistrar: ScheduledTaskRegistrar) {
        taskRegistrar.addFixedDelayTask(::pollAndDispatch, properties.pollInterval)
    }

    /**
     * Claims a batch of messages via [OutboxDispatchTx.claimBatch] and
     * dispatches each one to Kafka outside any DB transaction. Safe to run on
     * multiple instances — `FOR UPDATE SKIP LOCKED` guarantees each row is
     * claimed by exactly one poller, though order per key then holds only
     * within one instance's batches.
     */
    fun pollAndDispatch() {
        val now = Instant.now()
        val claimed =
            dispatchTx.claimBatch(
                maxRetries = properties.maxRetries,
                retriableBefore = now - properties.retryCooldown,
                stuckBefore = now - properties.stuckThreshold,
                batchSize = properties.batchSize,
            )
        if (claimed.isEmpty()) return

        logger.debug("Claimed {} outbox message(s) for dispatch", claimed.size)
        val heldBack = mutableSetOf<Pair<String, String>>()
        claimed.forEach { message ->
            val stream = message.topic to message.key
            if (stream in heldBack) {
                dispatchTx.release(message)
            } else if (!FlowId.within(FlowId.of(message.flowId)) { publishedToKafka(message) }) {
                heldBack += stream
            }
        }
    }

    private fun publishedToKafka(message: OutboxMessage): Boolean {
        try {
            val result = kafkaTemplate.send(cloudEventOf(message)).get(properties.sendTimeout.toMillis(), TimeUnit.MILLISECONDS)

            logger.info(
                "Published outbox message: eventId={}, topic={}, partition={}, offset={}",
                message.eventId,
                message.topic,
                result.recordMetadata.partition(),
                result.recordMetadata.offset(),
            )
            dispatchTx.markCompleted(message)
            return true
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            recordFailedAttempt(message, e)
            return false
        } catch (e: Exception) {
            recordFailedAttempt(message, e)
            return false
        }
    }

    private fun cloudEventOf(message: OutboxMessage): ProducerRecord<String, ByteArray> {
        val attributes =
            mapOf(
                CloudEventHeaders.SPEC_VERSION to CLOUD_EVENTS_VERSION,
                CloudEventHeaders.ID to message.eventId,
                CloudEventHeaders.SOURCE to source,
                CloudEventHeaders.TYPE to message.type,
                CloudEventHeaders.TIME to message.createdAt.toString(),
                CloudEventHeaders.SUBJECT to message.subject,
                CloudEventHeaders.CORRELATION_ID to message.sagaId,
                CloudEventHeaders.FLOW_ID to message.flowId,
                CloudEventHeaders.CONTENT_TYPE to AVRO,
            )
        val record = ProducerRecord(message.topic, message.key, message.payload)
        for ((name, value) in attributes) {
            if (value != null) record.headers().add(name, value.toByteArray())
        }
        return record
    }

    private fun recordFailedAttempt(
        message: OutboxMessage,
        e: Exception,
    ) {
        logger.error(
            "Failed to publish outbox message: eventId={}, topic={}, attempt={}/{} — {}",
            message.eventId,
            message.topic,
            message.retryCount + 1,
            properties.maxRetries,
            e.message,
            e,
        )
        dispatchTx.rescheduleOrDeadLetter(
            message = message,
            error = e.message ?: UNKNOWN_ERROR,
            maxRetries = properties.maxRetries,
        )
        if (message.retryCount + 1 >= properties.maxRetries) {
            logger.error(
                "Dead-lettered outbox message after {} attempts: eventId={}, topic={}",
                properties.maxRetries,
                message.eventId,
                message.topic,
            )
        }
    }

    /**
     * Creates a new outbox message for a raw topic name.
     *
     * The payload must already be serialized to Avro ([ByteArray]), and says
     * only what the message is about; [context] says the rest.
     */
    @Transactional
    fun saveOutboxMessage(
        topic: String,
        key: String,
        payload: ByteArray,
        context: MessageContext,
    ): OutboxMessage {
        val message =
            outboxMessageFactory.create(
                topic = topic,
                key = key,
                payload = payload,
                context = context,
            )

        return outboxRepository.save(message)
    }

    private companion object {
        private const val UNKNOWN_ERROR = "Unknown error"
        private const val CLOUD_EVENTS_VERSION = "1.0"
        private const val AVRO = "application/avro"
    }
}
