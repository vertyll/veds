package com.vertyll.veds.projectmanagement.task.application.port.inbound

import java.util.UUID

/** Follows what a project does to its statuses and categories: lets go of a removed one, and of what a status stood for. */
interface ProjectLabelChangeUseCase {
    fun statusRemoved(statusId: UUID)

    /** The tasks in the status count as finished from now on, or no longer do. */
    fun statusCompletionChanged(
        statusId: UUID,
        completed: Boolean,
    )

    fun categoryRemoved(categoryId: UUID)
}
