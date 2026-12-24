package com.vertyll.veds.projectmanagement.task.application.dto

import java.time.LocalDate

/** The tasks created and completed in the week that starts on [startsOn], a Monday. */
data class WeekFlow(
    val startsOn: LocalDate,
    val created: Int,
    val completed: Int,
)
