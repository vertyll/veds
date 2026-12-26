package com.vertyll.veds.projectmanagement.task.infrastructure.kafka.producer

import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskEventPublisherPort
import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskComment
import com.vertyll.veds.projectmanagement.task.infrastructure.kafka.TaskEventTypes
import com.vertyll.veds.projectmanagement.task.infrastructure.kafka.TaskKafkaTopics
import com.vertyll.veds.shared.messaging.avro.AvroPayloadSerializer
import com.vertyll.veds.shared.messaging.kafka.KafkaOutboxProcessor
import com.vertyll.veds.shared.messaging.kafka.contract.MessageContext
import com.vertyll.veds.task.TaskArchivedEvent
import com.vertyll.veds.task.TaskAssignedEvent
import com.vertyll.veds.task.TaskCommentAddedEvent
import com.vertyll.veds.task.TaskCreatedEvent
import com.vertyll.veds.task.TaskStatusChangedEvent
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class KafkaTaskEventPublisherAdapter(
    private val kafkaOutboxProcessor: KafkaOutboxProcessor,
    private val avroPayloadSerializer: AvroPayloadSerializer,
) : TaskEventPublisherPort {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun publishTaskCreated(task: Task) {
        val event =
            TaskCreatedEvent
                .newBuilder()
                .setTaskId(task.id.toString())
                .setProjectId(task.projectId.toString())
                .setName(task.name)
                .setCreatedBy(task.createdBy.toString())
                .setAssigneeIds(task.assigneeIds.map { it.toString() })
                .setVersion(task.storedVersion())
                .build()
        enqueue(topic = TaskKafkaTopics.TASK_CREATED, type = TaskEventTypes.TASK_CREATED, subject = task.id, event = event)
    }

    override fun publishTaskAssigned(
        task: Task,
        assignedBy: UUID,
    ) {
        val event =
            TaskAssignedEvent
                .newBuilder()
                .setTaskId(task.id.toString())
                .setProjectId(task.projectId.toString())
                .setAssigneeIds(task.assigneeIds.map { it.toString() })
                .setAssignedBy(assignedBy.toString())
                .setVersion(task.storedVersion())
                .build()
        enqueue(topic = TaskKafkaTopics.TASK_ASSIGNED, type = TaskEventTypes.TASK_ASSIGNED, subject = task.id, event = event)
    }

    override fun publishTaskStatusChanged(
        task: Task,
        changedBy: UUID,
    ) {
        val event =
            TaskStatusChangedEvent
                .newBuilder()
                .setTaskId(task.id.toString())
                .setProjectId(task.projectId.toString())
                .setStatusId(task.statusId?.toString())
                .setChangedBy(changedBy.toString())
                .setVersion(task.storedVersion())
                .build()
        enqueue(topic = TaskKafkaTopics.TASK_STATUS_CHANGED, type = TaskEventTypes.TASK_STATUS_CHANGED, subject = task.id, event = event)
    }

    override fun publishTaskArchived(task: Task) {
        val event =
            TaskArchivedEvent
                .newBuilder()
                .setTaskId(task.id.toString())
                .setProjectId(task.projectId.toString())
                .setVersion(task.storedVersion())
                .build()
        enqueue(topic = TaskKafkaTopics.TASK_ARCHIVED, type = TaskEventTypes.TASK_ARCHIVED, subject = task.id, event = event)
    }

    override fun publishCommentAdded(
        comment: TaskComment,
        projectId: UUID,
        excerpt: String,
    ) {
        val event =
            TaskCommentAddedEvent
                .newBuilder()
                .setTaskId(comment.taskId.toString())
                .setProjectId(projectId.toString())
                .setCommentId(comment.id.toString())
                .setAuthorId(comment.authorId.toString())
                .setExcerpt(excerpt)
                .setVersion(comment.storedVersion())
                .build()
        enqueue(topic = TaskKafkaTopics.TASK_COMMENT_ADDED, type = TaskEventTypes.TASK_COMMENT_ADDED, subject = comment.id, event = event)
    }

    private fun enqueue(
        topic: String,
        type: String,
        subject: UUID,
        event: Any,
    ) {
        val payload = avroPayloadSerializer.serialize(topic, event)
        kafkaOutboxProcessor.saveOutboxMessage(
            topic = topic,
            key = subject.toString(),
            payload = payload,
            context = MessageContext(type = type, subject = subject.toString()),
        )
        logger.debug("Saved {} to outbox for {}", topic, subject)
    }
}

private fun Task.storedVersion(): Long = checkNotNull(version) { ALREADY_STORED }

private fun TaskComment.storedVersion(): Long = checkNotNull(version) { ALREADY_STORED }

// The version orders the events about one aggregate, so it is the one the change was stored with.
private const val ALREADY_STORED = "an event is published about what is already stored"
