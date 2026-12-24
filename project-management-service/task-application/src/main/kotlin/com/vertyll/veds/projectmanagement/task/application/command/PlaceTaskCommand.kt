package com.vertyll.veds.projectmanagement.task.application.command

import java.util.UUID

/** Puts a task in a status and a sprint, right before another task, or last. */
data class PlaceTaskCommand(
    val statusId: UUID?,
    val sprintId: UUID?,
    val beforeTaskId: UUID?,
)
