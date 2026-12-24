@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.domain.model

import java.time.Instant
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

data class TaskLink(
    val id: UUID = Uuid.generateV7().toJavaUuid(),
    val sourceId: UUID,
    val targetId: UUID,
    val type: TaskLinkType,
    val createdAt: Instant = Instant.now(),
) {
    init {
        require(sourceId != targetId) { "a task cannot be linked to itself" }
    }
}
