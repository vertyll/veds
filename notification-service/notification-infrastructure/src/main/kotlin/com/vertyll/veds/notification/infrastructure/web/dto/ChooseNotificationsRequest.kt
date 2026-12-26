package com.vertyll.veds.notification.infrastructure.web.dto

import jakarta.validation.constraints.AssertTrue
import java.util.UUID

/** The notifications an action takes: those named, or [all] of the caller's, which has to be said. */
data class ChooseNotificationsRequest(
    val notificationIds: Set<UUID> = emptySet(),
    val all: Boolean = false,
) {
    @AssertTrue(message = "validation.notification.idsRequired")
    fun isChosen(): Boolean = all == notificationIds.isEmpty()
}
