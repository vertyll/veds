package com.vertyll.veds.projectmanagement.task.application.dto

import java.time.LocalDate

/** The tasks created and completed in the week that starts on [startDate], a Monday. */
data class WeekFlow(
    val startDate: LocalDate,
    val created: Int,
    val completed: Int,
)
