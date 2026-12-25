package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.SprintOutcome

data class SprintOutcomeResponse(
    val totalTasks: Int,
    val completedTasks: Int,
    val totalPoints: Int,
    val completedPoints: Int,
) {
    companion object {
        fun from(outcome: SprintOutcome): SprintOutcomeResponse =
            SprintOutcomeResponse(
                totalTasks = outcome.totalTasks,
                completedTasks = outcome.completedTasks,
                totalPoints = outcome.totalPoints,
                completedPoints = outcome.completedPoints,
            )
    }
}
