package com.vertyll.veds.projectmanagement.task.domain.model

import java.util.UUID

/**
 * Who reads tasks: one restricted to a role is listed for its creator, its assignees and whoever may see restricted tasks.
 * A comment for the team is read by its author and whoever may see such comments.
 */
data class TaskReader(
    val userId: UUID,
    val seesRestricted: Boolean,
    val seesTeamComments: Boolean,
)
