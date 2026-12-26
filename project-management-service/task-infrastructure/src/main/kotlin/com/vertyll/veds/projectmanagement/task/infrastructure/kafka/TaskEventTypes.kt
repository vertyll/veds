package com.vertyll.veds.projectmanagement.task.infrastructure.kafka

/** The CloudEvents types of the messages the task module publishes. */
internal object TaskEventTypes {
    const val TASK_CREATED = "com.vertyll.veds.task.created"
    const val TASK_ASSIGNED = "com.vertyll.veds.task.assigned"
    const val TASK_STATUS_CHANGED = "com.vertyll.veds.task.status_changed"
    const val TASK_ARCHIVED = "com.vertyll.veds.task.archived"
    const val TASK_COMMENT_ADDED = "com.vertyll.veds.task_comment.added"
}
