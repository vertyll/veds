package com.vertyll.veds.projectmanagement.task.infrastructure.kafka

internal object TaskKafkaTopics {
    const val TASK_CREATED = "task-created"
    const val TASK_ASSIGNED = "task-assigned"
    const val TASK_STATUS_CHANGED = "task-status-changed"
    const val TASK_ARCHIVED = "task-archived"
    const val TASK_COMMENT_ADDED = "task-comment-added"
}
