package com.vertyll.veds.projectmanagement.task.application

import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskEventPublisherPort
import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskComment
import java.util.UUID

internal class RecordingTaskEventPublisher : TaskEventPublisherPort {
    val published = mutableListOf<String>()
    val excerpts = mutableListOf<String>()

    override fun publishTaskCreated(task: Task) {
        published += "TaskCreated(${task.id})"
    }

    override fun publishTaskAssigned(
        task: Task,
        assignedBy: UUID,
    ) {
        published += "TaskAssigned(${task.id},${task.assigneeIds.size})"
    }

    override fun publishTaskStatusChanged(
        task: Task,
        changedBy: UUID,
    ) {
        published += "TaskStatusChanged(${task.id},${task.statusId})"
    }

    override fun publishTaskArchived(task: Task) {
        published += "TaskArchived(${task.id})"
    }

    override fun publishCommentAdded(
        comment: TaskComment,
        projectId: UUID,
        excerpt: String,
    ) {
        published += "CommentAdded(${comment.taskId},${comment.id})"
        excerpts += excerpt
    }
}
