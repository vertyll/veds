package com.vertyll.veds.projectmanagement.task.infrastructure.project

import com.vertyll.veds.projectmanagement.project.domain.event.ProjectModuleEvent
import com.vertyll.veds.projectmanagement.task.application.port.inbound.ProjectLabelChangeUseCase
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component

/** Runs inside the project module's transaction, so a label and its last use disappear together or not at all. */
@Component
internal class ProjectModuleEventListener(
    private val labelChanges: ProjectLabelChangeUseCase,
) {
    @EventListener
    fun on(event: ProjectModuleEvent) =
        when (event) {
            is ProjectModuleEvent.StatusRemoved -> labelChanges.statusRemoved(event.statusId)
            is ProjectModuleEvent.StatusCompletionChanged -> labelChanges.statusCompletionChanged(event.statusId, event.completed)
            is ProjectModuleEvent.CategoryRemoved -> labelChanges.categoryRemoved(event.categoryId)
        }
}
