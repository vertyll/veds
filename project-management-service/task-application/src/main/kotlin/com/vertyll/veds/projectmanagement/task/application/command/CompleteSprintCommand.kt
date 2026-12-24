package com.vertyll.veds.projectmanagement.task.application.command

import java.util.UUID

/** [nextSprintId] is where the unfinished tasks go; without it they return to the backlog. */
data class CompleteSprintCommand(
    val nextSprintId: UUID?,
)
