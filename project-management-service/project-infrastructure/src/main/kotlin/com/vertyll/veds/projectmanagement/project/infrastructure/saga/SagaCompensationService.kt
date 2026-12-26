package com.vertyll.veds.projectmanagement.project.infrastructure.saga

import com.vertyll.veds.projectmanagement.project.application.saga.model.ProjectCompensationCommand
import com.vertyll.veds.projectmanagement.project.infrastructure.config.SagaConfig
import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.entity.SagaStepJpaEntity
import com.vertyll.veds.shared.messaging.kafka.CloudEventHeaders
import com.vertyll.veds.shared.messaging.kafka.ProcessedEventGuard
import com.vertyll.veds.shared.saga.engine.SagaCompensationEngine
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.messaging.handler.annotation.Header
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
internal class SagaCompensationService(
    private val sagaCompensationEngine: SagaCompensationEngine<SagaStepJpaEntity, ProjectCompensationCommand>,
    private val processedEventGuard: ProcessedEventGuard,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @KafkaListener(topics = [SagaConfig.SAGA_COMPENSATION_TOPIC])
    @Transactional
    fun handleCompensationEvent(
        @Payload payload: ByteArray,
        @Header(CloudEventHeaders.ID) eventId: String,
    ) {
        if (!processedEventGuard.claim(eventId, CONSUMER_GROUP)) {
            logger.info("Skipping duplicate compensation event: eventId={}", eventId)
            return
        }
        sagaCompensationEngine.handleCompensationEvent(payload)
    }

    private companion object {
        const val CONSUMER_GROUP = "project-management-service:saga-compensation"
    }
}
