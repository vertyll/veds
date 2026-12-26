package com.vertyll.veds.mail.infrastructure.kafka.producer

import com.vertyll.veds.mail.application.port.outbound.MailFeedbackEventPublisherPort
import com.vertyll.veds.mail.infrastructure.kafka.MailEventTypes
import com.vertyll.veds.mail.infrastructure.kafka.MailKafkaTopics
import com.vertyll.veds.mail.mail.MailFailedEvent
import com.vertyll.veds.mail.mail.MailSentEvent
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.kafka.KafkaOutboxProcessor
import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
internal class KafkaMailFeedbackEventPublisherAdapter(
    private val avroPayloadSerializer: AvroPayloadSerializer,
    private val kafkaOutboxProcessor: KafkaOutboxProcessor,
) : MailFeedbackEventPublisherPort {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun publishMailSent(
        originSagaId: String,
        requestId: String,
    ) {
        val event =
            MailSentEvent
                .newBuilder()
                .setRequestId(requestId)
                .build()
        val payload = avroPayloadSerializer.serialize(MailKafkaTopics.MAIL_SENT, event)
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = MailKafkaTopics.MAIL_SENT,
            key = originSagaId,
            payload = payload,
            context =
                MessageContext(
                    type = MailEventTypes.MAIL_SENT,
                    subject = requestId,
                    sagaId = originSagaId,
                ),
        )
        logger.debug("Outbox MAIL_SENT for sagaId={}", originSagaId)
    }

    override fun publishMailFailed(
        originSagaId: String,
        requestId: String,
        error: String,
    ) {
        val event =
            MailFailedEvent
                .newBuilder()
                .setRequestId(requestId)
                .setError(error)
                .build()
        val payload = avroPayloadSerializer.serialize(MailKafkaTopics.MAIL_FAILED, event)
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = MailKafkaTopics.MAIL_FAILED,
            key = originSagaId,
            payload = payload,
            context =
                MessageContext(
                    type = MailEventTypes.MAIL_FAILED,
                    subject = requestId,
                    sagaId = originSagaId,
                ),
        )
        logger.debug("Outbox MAIL_FAILED for sagaId={} error={}", originSagaId, error)
    }
}
