package com.vertyll.veds.projectmanagement.task.application.port.outbound

import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskComment
import java.util.UUID

/** Announces tasks and comments as they were last stored. */
interface TaskEventPublisherPort {
    fun publishTaskCreated(task: Task)

    fun publishTaskAssigned(
        task: Task,
        assignedBy: UUID,
    )

    fun publishTaskStatusChanged(
        task: Task,
        changedBy: UUID,
    )

    fun publishTaskArchived(task: Task)

    fun publishCommentAdded(
        comment: TaskComment,
        projectId: UUID,
        excerpt: String,
    )
}
