package com.vertyll.veds.file.infrastructure.kafka.producer

import com.vertyll.veds.file.FileDeletedEvent
import com.vertyll.veds.file.application.port.outbound.FileEventPublisherPort
import com.vertyll.veds.file.domain.model.FileScope
import com.vertyll.veds.file.domain.model.StoredFile
import com.vertyll.veds.file.infrastructure.kafka.FileEventTypes
import com.vertyll.veds.file.infrastructure.kafka.FileKafkaTopics
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.kafka.KafkaOutboxProcessor
import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import com.vertyll.veds.file.FileScope as EventFileScope

@Component
internal class KafkaFileEventPublisherAdapter(
    private val kafkaOutboxProcessor: KafkaOutboxProcessor,
    private val avroPayloadSerializer: AvroPayloadSerializer,
) : FileEventPublisherPort {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun publishFileDeleted(file: StoredFile) {
        val event =
            FileDeletedEvent
                .newBuilder()
                .setFileId(file.id.toString())
                .setScope(file.scope.toEventScope())
                .setScopeId(file.scopeId?.toString())
                .setVersion(checkNotNull(file.version) { "an event is published about what is already stored" })
                .build()
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = FileKafkaTopics.FILE_DELETED,
            key = file.id.toString(),
            payload = avroPayloadSerializer.serialize(FileKafkaTopics.FILE_DELETED, event),
            context = MessageContext(type = FileEventTypes.FILE_DELETED, subject = file.id.toString()),
        )
        logger.debug("Saved {} to outbox for file {}", FileKafkaTopics.FILE_DELETED, file.id)
    }

    private fun FileScope.toEventScope(): EventFileScope =
        when (this) {
            FileScope.USER_AVATAR -> EventFileScope.USER_AVATAR
            FileScope.PROJECT_ICON -> EventFileScope.PROJECT_ICON
            FileScope.TASK_ATTACHMENT -> EventFileScope.TASK_ATTACHMENT
        }
}
