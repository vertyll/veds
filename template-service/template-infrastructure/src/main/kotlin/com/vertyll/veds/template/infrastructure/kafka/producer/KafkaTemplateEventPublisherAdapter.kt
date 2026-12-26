package com.vertyll.veds.template.infrastructure.kafka.producer

import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.kafka.KafkaOutboxProcessor
import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import com.vertyll.veds.template.TemplateFailedEvent
import com.vertyll.veds.template.TemplateProcessedEvent
import com.vertyll.veds.template.application.port.outbound.TemplateEventPublisherPort
import com.vertyll.veds.template.infrastructure.kafka.TemplateEventTypes
import com.vertyll.veds.template.infrastructure.kafka.TemplateKafkaTopics
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
internal class KafkaTemplateEventPublisherAdapter(
    private val kafkaOutboxProcessor: KafkaOutboxProcessor,
    private val avroPayloadSerializer: AvroPayloadSerializer,
) : TemplateEventPublisherPort {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun publishTemplateProcessed(
        sagaId: String,
        templateId: Long,
        payload: Map<String, Any>,
    ) {
        val event =
            TemplateProcessedEvent
                .newBuilder()
                .setTemplateId(templateId)
                .setPayload(payload.mapValues { it.value.toString() })
                .build()
        val bytes = avroPayloadSerializer.serialize(TemplateKafkaTopics.TEMPLATE_PROCESSED, event)
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = TemplateKafkaTopics.TEMPLATE_PROCESSED,
            key = sagaId,
            payload = bytes,
            context =
                MessageContext(
                    type = TemplateEventTypes.TEMPLATE_PROCESSED,
                    subject = templateId.toString(),
                    sagaId = sagaId,
                ),
        )
        logger.info("Published TEMPLATE_PROCESSED for templateId=$templateId (sagaId=$sagaId)")
    }

    override fun publishTemplateFailed(
        sagaId: String,
        templateId: Long?,
        error: String,
    ) {
        val event =
            TemplateFailedEvent
                .newBuilder()
                .setTemplateId(templateId)
                .setError(error)
                .build()
        val bytes = avroPayloadSerializer.serialize(TemplateKafkaTopics.TEMPLATE_FAILED, event)
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = TemplateKafkaTopics.TEMPLATE_FAILED,
            key = sagaId,
            payload = bytes,
            context =
                MessageContext(
                    type = TemplateEventTypes.TEMPLATE_FAILED,
                    subject = templateId?.toString() ?: sagaId,
                    sagaId = sagaId,
                ),
        )
        logger.info("Published TEMPLATE_FAILED for templateId=$templateId (sagaId=$sagaId): $error")
    }
}
