package com.vertyll.veds.projectmanagement.task.infrastructure.project

import com.vertyll.veds.projectmanagement.project.domain.event.ProjectModuleEvent
import com.vertyll.veds.projectmanagement.task.application.port.inbound.ProjectLabelRemovalUseCase
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component

/** Runs inside the project module's transaction, so a label and its last use disappear together or not at all. */
@Component
internal class ProjectModuleEventListener(
    private val labelRemovals: ProjectLabelRemovalUseCase,
) {
    @EventListener
    fun on(event: ProjectModuleEvent) =
        when (event) {
            is ProjectModuleEvent.StatusRemoved -> labelRemovals.statusRemoved(event.statusId)
            is ProjectModuleEvent.CategoryRemoved -> labelRemovals.categoryRemoved(event.categoryId)
        }
}
