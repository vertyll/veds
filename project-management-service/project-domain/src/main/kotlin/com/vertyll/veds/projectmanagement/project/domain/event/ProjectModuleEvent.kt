package com.vertyll.veds.projectmanagement.project.domain.event

import java.util.UUID

/**
 * A fact the project module tells the other modules of this service, inside the transaction that
 * made it true. What other services learn goes to Kafka through the outbox instead.
 */
sealed interface ProjectModuleEvent {
    data class StatusRemoved(
        val statusId: UUID,
    ) : ProjectModuleEvent

    /** The status now stands for finished work, or no longer does. */
    data class StatusCompletionChanged(
        val statusId: UUID,
        val completed: Boolean,
    ) : ProjectModuleEvent

    data class CategoryRemoved(
        val categoryId: UUID,
    ) : ProjectModuleEvent
}
