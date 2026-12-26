package com.vertyll.veds.projectmanagement.project.infrastructure.kafka.consumer

import com.vertyll.veds.mail.mail.MailFailedEvent
import com.vertyll.veds.projectmanagement.project.application.port.inbound.MailFeedbackUseCase
import com.vertyll.veds.shared.messaging.avro.AvroPayloadDeserializer
import com.vertyll.veds.shared.messaging.kafka.CloudEventHeaders
import com.vertyll.veds.shared.messaging.kafka.ProcessedEventGuard
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.messaging.handler.annotation.Header
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
internal class MailFeedbackConsumerAdapter(
    private val avroPayloadDeserializer: AvroPayloadDeserializer,
    private val mailFeedbackService: MailFeedbackUseCase,
    private val processedEventGuard: ProcessedEventGuard,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @KafkaListener(topics = [MAIL_SENT])
    @Transactional
    fun handleMailSent(
        @Header(CloudEventHeaders.ID) eventId: String,
        @Header(name = CloudEventHeaders.CORRELATION_ID, required = false) sagaId: String?,
    ) {
        if (!claim(eventId, CONSUMER_GROUP_MAIL_SENT)) return
        try {
            mailFeedbackService.handleMailSent(sagaId)
        } catch (e: Exception) {
            logger.error("Failed to process MailSentEvent: {} - will be retried / sent to DLT", e.message, e)
            throw e
        }
    }

    @KafkaListener(topics = [MAIL_FAILED])
    @Transactional
    fun handleMailFailed(
        @Payload payload: ByteArray,
        @Header(CloudEventHeaders.ID) eventId: String,
        @Header(name = CloudEventHeaders.CORRELATION_ID, required = false) sagaId: String?,
    ) {
        if (!claim(eventId, CONSUMER_GROUP_MAIL_FAILED)) return
        try {
            val event = avroPayloadDeserializer.deserialize(MAIL_FAILED, payload) as MailFailedEvent
            mailFeedbackService.handleMailFailed(sagaId = sagaId, error = event.error)
        } catch (e: Exception) {
            logger.error("Failed to process MailFailedEvent: {} - will be retried / sent to DLT", e.message, e)
            throw e
        }
    }

    private fun claim(
        eventId: String,
        consumerGroup: String,
    ): Boolean {
        if (!processedEventGuard.claim(eventId, consumerGroup)) {
            logger.info("Skipping duplicate event {} for {}", eventId, consumerGroup)
            return false
        }
        return true
    }

    private companion object {
        const val MAIL_SENT = "mail-sent"
        const val MAIL_FAILED = "mail-failed"
        const val CONSUMER_GROUP_MAIL_SENT = "project-management-service:mail-sent"
        const val CONSUMER_GROUP_MAIL_FAILED = "project-management-service:mail-failed"
    }
}
