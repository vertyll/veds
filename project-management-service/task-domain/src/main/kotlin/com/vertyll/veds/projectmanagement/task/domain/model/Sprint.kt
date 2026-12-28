@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.domain.model

import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

/** A stretch of time a project's team plans tasks into. A project runs one at a time. */
data class Sprint(
    val id: UUID = Uuid.generateV7().toJavaUuid(),
    val projectId: UUID,
    val name: String,
    val goal: String? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val state: SprintState = SprintState.PLANNED,
    val committedPoints: Int? = null,
    val outcome: SprintOutcome? = null,
    val completedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val version: Long? = null,
) {
    val isPlanned: Boolean
        get() = state == SprintState.PLANNED

    val isActive: Boolean
        get() = state == SprintState.ACTIVE

    val isCompleted: Boolean
        get() = state == SprintState.COMPLETED

    init {
        require(name.isNotBlank()) { "sprint name must not be blank" }
        require(startDate == null || endDate == null || !endDate.isBefore(startDate)) { "a sprint must not end before it starts" }
        require(state == SprintState.PLANNED || (startDate != null && endDate != null)) { "a started sprint has its dates" }
        require(isCompleted == (outcome != null)) { "a sprint has an outcome once it is completed" }
    }

    fun describe(
        newName: String,
        newGoal: String?,
        newStartDate: LocalDate?,
        newEndDate: LocalDate?,
    ): Sprint =
        copy(
            name = newName,
            goal = newGoal,
            startDate = newStartDate,
            endDate = newEndDate,
            updatedAt = Instant.now(),
        )

    fun start(
        from: LocalDate,
        until: LocalDate,
        points: Int,
    ): Sprint {
        check(isPlanned) { "only a planned sprint can be started" }
        return copy(
            state = SprintState.ACTIVE,
            startDate = from,
            endDate = until,
            committedPoints = points,
            updatedAt = Instant.now(),
        )
    }

    fun complete(reached: SprintOutcome): Sprint {
        check(isActive) { "only an active sprint can be completed" }
        val now = Instant.now()
        return copy(state = SprintState.COMPLETED, outcome = reached, completedAt = now, updatedAt = now)
    }

    companion object {
        fun create(
            projectId: UUID,
            name: String,
            goal: String?,
            startDate: LocalDate?,
            endDate: LocalDate?,
        ): Sprint = Sprint(projectId = projectId, name = name, goal = goal, startDate = startDate, endDate = endDate)
    }
}
