package com.vertyll.veds.shared.messaging.kafka

import com.vertyll.veds.shared.messaging.kafka.contract.OutboxStatus
import com.vertyll.veds.shared.messaging.kafka.persistence.outbox.OutboxEntity
import org.apache.kafka.clients.producer.ProducerRecord
import org.apache.kafka.clients.producer.RecordMetadata
import org.apache.kafka.common.TopicPartition
import org.junit.jupiter.api.Test
import org.springframework.kafka.core.DefaultKafkaProducerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.support.SendResult
import org.springframework.scheduling.config.ScheduledTaskRegistrar
import java.time.Duration
import java.util.concurrent.CompletableFuture
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The poller is what turns a promised event into a published one. Everything it does happens after
 * the business transaction has already committed, so a message it drops is lost outright and one it
 * gives up on too early is an event the rest of the system never sees.
 */
internal class OutboxDispatchTest {
    private val sent = mutableListOf<ProducerRecord<String, ByteArray>>()
    private var failWith: Exception? = null
    private var refusedEventIds: Set<String> = emptySet()

    /** A broker that records what it was asked to publish, and can be told to refuse. */
    private inner class RecordingKafkaTemplate : KafkaTemplate<String, ByteArray>(DefaultKafkaProducerFactory(emptyMap())) {
        override fun send(record: ProducerRecord<String, ByteArray>): CompletableFuture<SendResult<String, ByteArray>> {
            failWith?.let { return CompletableFuture.failedFuture(it) }
            if (record.header(CloudEventHeaders.ID) in refusedEventIds) {
                return CompletableFuture.failedFuture(IllegalStateException("broker refused"))
            }
            sent += record
            return CompletableFuture.completedFuture(
                SendResult(
                    record,
                    RecordMetadata(TopicPartition(record.topic(), 0), 0L, 0, 0L, 0, 0),
                ),
            )
        }
    }

    /** A broker that takes a message and never acknowledges it. */
    private class SilentKafkaTemplate : KafkaTemplate<String, ByteArray>(DefaultKafkaProducerFactory(emptyMap())) {
        override fun send(record: ProducerRecord<String, ByteArray>): CompletableFuture<SendResult<String, ByteArray>> = CompletableFuture()
    }

    private val repository = InMemoryOutboxRepository()
    private val properties = KafkaOutboxProperties(maxRetries = 3)

    private val processor =
        KafkaOutboxProcessor(
            outboxRepository = repository,
            outboxMessageFactory = TestOutboxMessageFactory(),
            kafkaTemplate = RecordingKafkaTemplate(),
            properties = properties,
            dispatchTx = OutboxDispatchTx(repository),
            source = SOURCE,
        )

    private fun givenClaimable(vararg messages: OutboxEntity) {
        repository.claimable = messages.toList()
    }

    @Test
    fun `an empty outbox publishes nothing`() {
        processor.pollAndDispatch()

        assertTrue(sent.isEmpty())
        assertTrue(repository.saved.isEmpty(), "an idle poll should not write to the outbox")
    }

    /** Claiming first is what stops a second instance of the service publishing the same row. */
    @Test
    fun `a claimed row is marked in flight before it is published`() {
        givenClaimable(testOutboxMessage(eventId = "e-1"))

        processor.pollAndDispatch()

        assertEquals(
            listOf(OutboxStatus.PROCESSING, OutboxStatus.COMPLETED),
            repository.transitions.map { it.second },
        )
    }

    @Test
    fun `the published message carries the row's topic, key and payload`() {
        givenClaimable(
            testOutboxMessage(eventId = "e-1", topic = "order-placed", key = "order-9", payload = byteArrayOf(4, 2)),
        )

        processor.pollAndDispatch()

        val record = sent.single()
        assertEquals("order-placed", record.topic())
        assertEquals("order-9", record.key())
        assertContentEquals(byteArrayOf(4, 2), record.value())
    }

    /** The headers are the contract: CloudEvents in binary mode, and nothing beside it. */
    @Test
    fun `the message carries its context as CloudEvents headers`() {
        val row =
            testOutboxMessage(
                eventId = "e-1",
                sagaId = "saga-1",
                flowId = "flow-7",
                type = "com.vertyll.veds.order.placed",
                subject = "order-9",
            )
        givenClaimable(row)

        processor.pollAndDispatch()

        assertEquals(
            mapOf(
                "ce_specversion" to "1.0",
                "ce_id" to "e-1",
                "ce_source" to SOURCE,
                "ce_type" to "com.vertyll.veds.order.placed",
                "ce_time" to row.createdAt.toString(),
                "ce_subject" to "order-9",
                "ce_correlationid" to "saga-1",
                "ce_flowid" to "flow-7",
                "content-type" to "application/avro",
            ),
            sent.single().headers().associate { it.key() to it.value().decodeToString() },
        )
    }

    @Test
    fun `a message outside a saga has no correlation id`() {
        givenClaimable(testOutboxMessage(eventId = "e-1", sagaId = null))

        processor.pollAndDispatch()

        assertNull(sent.single().header(CloudEventHeaders.CORRELATION_ID))
    }

    /** Consumers deduplicate on this header — without it an at-least-once delivery becomes a duplicate. */
    @Test
    fun `the event id travels with the message`() {
        givenClaimable(testOutboxMessage(eventId = "e-1"))

        processor.pollAndDispatch()

        assertEquals("e-1", sent.single().header(CloudEventHeaders.ID))
    }

    @Test
    fun `a published row is completed and not offered again`() {
        givenClaimable(testOutboxMessage(eventId = "e-1"))

        processor.pollAndDispatch()

        assertEquals(OutboxStatus.COMPLETED, repository.latest("e-1").status)
    }

    @Test
    fun `the whole claimed batch is published`() {
        givenClaimable(
            testOutboxMessage(eventId = "e-1"),
            testOutboxMessage(eventId = "e-2"),
            testOutboxMessage(eventId = "e-3"),
        )

        processor.pollAndDispatch()

        assertEquals(listOf("e-1", "e-2", "e-3"), sent.map { it.header(CloudEventHeaders.ID) })
    }

    /**
     * A broker that is momentarily unavailable must not cost the event. The row goes back to
     * PENDING with the attempt counted, which is what the next poll picks up.
     */
    @Test
    fun `a refused publish is queued for another attempt`() {
        givenClaimable(testOutboxMessage(eventId = "e-1"))
        failWith = IllegalStateException("broker unavailable")

        processor.pollAndDispatch()

        val row = repository.latest("e-1")
        assertEquals(OutboxStatus.PENDING, row.status)
        assertEquals(1, row.retryCount)
        assertTrue(row.errorMessage!!.contains("broker unavailable"))
    }

    /**
     * Retrying forever would keep a permanently undeliverable message in every batch, starving the
     * rows behind it. On the last allowed attempt the row leaves the queue for good.
     */
    @Test
    fun `a message that exhausts its attempts is dead-lettered`() {
        givenClaimable(testOutboxMessage(eventId = "e-1", retryCount = properties.maxRetries - 1))
        failWith = IllegalStateException("still unavailable")

        processor.pollAndDispatch()

        assertEquals(OutboxStatus.DEAD_LETTERED, repository.latest("e-1").status)
    }

    @Test
    fun `a message one attempt short of the limit is still retried`() {
        givenClaimable(testOutboxMessage(eventId = "e-1", retryCount = properties.maxRetries - 2))
        failWith = IllegalStateException("still unavailable")

        processor.pollAndDispatch()

        assertEquals(OutboxStatus.PENDING, repository.latest("e-1").status)
    }

    /** One undeliverable row must not hold up the rest of the batch behind it. */
    @Test
    fun `a failure does not abandon the rest of the batch`() {
        givenClaimable(
            testOutboxMessage(eventId = "e-1", key = "order-1"),
            testOutboxMessage(eventId = "e-2", key = "order-2"),
        )
        refusedEventIds = setOf("e-1")

        processor.pollAndDispatch()

        assertEquals(OutboxStatus.PENDING, repository.latest("e-1").status)
        assertEquals(OutboxStatus.COMPLETED, repository.latest("e-2").status)
    }

    /**
     * Events about one aggregate share a key, and a consumer must see them in the order they were
     * written. A later event waits behind a failed earlier one, unsent and with no attempt counted.
     */
    @Test
    fun `a failure holds back the rest of the batch with the same key`() {
        givenClaimable(
            testOutboxMessage(eventId = "e-1", key = "order-1"),
            testOutboxMessage(eventId = "e-2", key = "order-1"),
            testOutboxMessage(eventId = "e-3", key = "order-2"),
        )
        refusedEventIds = setOf("e-1")

        processor.pollAndDispatch()

        assertEquals(listOf("e-3"), sent.map { it.header(CloudEventHeaders.ID) })
        assertEquals(OutboxStatus.PENDING, repository.latest("e-2").status)
        assertEquals(0, repository.latest("e-2").retryCount)
    }

    /** A broker that never answers must not hold the poller, and the attempt counts as failed. */
    @Test
    fun `a send the broker never acknowledges is given up after the send timeout`() {
        givenClaimable(testOutboxMessage(eventId = "e-1"))

        KafkaOutboxProcessor(
            outboxRepository = repository,
            outboxMessageFactory = TestOutboxMessageFactory(),
            kafkaTemplate = SilentKafkaTemplate(),
            properties = KafkaOutboxProperties(sendTimeout = Duration.ofMillis(50)),
            dispatchTx = OutboxDispatchTx(repository),
            source = SOURCE,
        ).pollAndDispatch()

        assertEquals(OutboxStatus.PENDING, repository.latest("e-1").status)
        assertEquals(1, repository.latest("e-1").retryCount)
    }

    /** A poller stopped while it waits keeps the interrupt for its caller and counts the attempt as failed. */
    @Test
    fun `an interrupted wait for the broker counts as a failed attempt and keeps the interrupt`() {
        givenClaimable(testOutboxMessage(eventId = "e-1"))
        val silentProcessor =
            KafkaOutboxProcessor(
                outboxRepository = repository,
                outboxMessageFactory = TestOutboxMessageFactory(),
                kafkaTemplate = SilentKafkaTemplate(),
                properties = properties,
                dispatchTx = OutboxDispatchTx(repository),
                source = SOURCE,
            )

        Thread.currentThread().interrupt()
        silentProcessor.pollAndDispatch()

        assertTrue(Thread.interrupted(), "the interrupt should be kept for the caller")
        assertEquals(OutboxStatus.PENDING, repository.latest("e-1").status)
        assertEquals(1, repository.latest("e-1").retryCount)
    }

    @Test
    fun `the poller runs again the poll interval after a poll ends`() {
        val registrar = ScheduledTaskRegistrar()

        KafkaOutboxProcessor(
            outboxRepository = repository,
            outboxMessageFactory = TestOutboxMessageFactory(),
            kafkaTemplate = RecordingKafkaTemplate(),
            properties = KafkaOutboxProperties(pollInterval = Duration.ofSeconds(7)),
            dispatchTx = OutboxDispatchTx(repository),
            source = SOURCE,
        ).configureTasks(registrar)

        assertEquals(listOf(Duration.ofSeconds(7)), registrar.fixedDelayTaskList.map { it.intervalDuration })
    }

    @Test
    fun `no more than a batch is claimed at once`() {
        givenClaimable(*(1..10).map { testOutboxMessage(eventId = "e-$it") }.toTypedArray())

        KafkaOutboxProcessor(
            outboxRepository = repository,
            outboxMessageFactory = TestOutboxMessageFactory(),
            kafkaTemplate = RecordingKafkaTemplate(),
            properties = KafkaOutboxProperties(batchSize = 4),
            dispatchTx = OutboxDispatchTx(repository),
            source = SOURCE,
        ).pollAndDispatch()

        assertEquals(4, sent.size)
    }

    private companion object {
        const val SOURCE = "/orders"

        fun ProducerRecord<String, ByteArray>.header(name: String): String? = headers().lastHeader(name)?.value()?.decodeToString()
    }
}
