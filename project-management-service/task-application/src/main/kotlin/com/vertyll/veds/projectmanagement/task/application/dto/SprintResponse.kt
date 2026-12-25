package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.model.SprintOutcome
import com.vertyll.veds.projectmanagement.task.domain.model.SprintState
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SprintResponse(
    val id: UUID,
    val project: ObjectReference,
    val name: String,
    val goal: String?,
    val startsOn: LocalDate?,
    val endsOn: LocalDate?,
    val state: SprintState,
    val committedPoints: Int?,
    val outcome: SprintOutcome?,
    val completedAt: Instant?,
    val version: Long?,
) {
    companion object {
        fun from(sprint: Sprint): SprintResponse =
            SprintResponse(
                id = sprint.id,
                project = ObjectReference(sprint.projectId),
                name = sprint.name,
                goal = sprint.goal,
                startsOn = sprint.startsOn,
                endsOn = sprint.endsOn,
                state = sprint.state,
                committedPoints = sprint.committedPoints,
                outcome = sprint.outcome,
                completedAt = sprint.completedAt,
                version = sprint.version,
            )
    }
}
