package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.model.SprintState
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SprintResponse(
    val id: UUID,
    val project: ObjectReference,
    val name: String,
    val goal: String?,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val state: SprintState,
    val committedPoints: Int?,
    val outcome: SprintOutcomeResponse?,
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
                startDate = sprint.startDate,
                endDate = sprint.endDate,
                state = sprint.state,
                committedPoints = sprint.committedPoints,
                outcome = sprint.outcome?.let(SprintOutcomeResponse::from),
                completedAt = sprint.completedAt,
                version = sprint.version,
            )
    }
}
