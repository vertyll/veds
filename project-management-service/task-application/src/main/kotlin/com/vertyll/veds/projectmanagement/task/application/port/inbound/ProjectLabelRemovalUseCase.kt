package com.vertyll.veds.projectmanagement.task.application.port.inbound

import java.util.UUID

/** Lets go of a status or category its project no longer has. */
interface ProjectLabelRemovalUseCase {
    fun statusRemoved(statusId: UUID)

    fun categoryRemoved(categoryId: UUID)
}
