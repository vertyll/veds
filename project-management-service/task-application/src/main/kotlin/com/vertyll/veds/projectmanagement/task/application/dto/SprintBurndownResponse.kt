package com.vertyll.veds.projectmanagement.task.application.dto

/** What is left of a sprint at the end of each day, up to today; the days ahead carry no numbers. */
data class SprintBurndownResponse(
    val sprint: SprintResponse,
    val totalPoints: Int,
    val totalTasks: Int,
    val days: List<BurndownDay>,
)
