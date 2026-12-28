package com.vertyll.veds.projectmanagement.task.application.command

import java.time.LocalDate

data class StartSprintCommand(
    val startDate: LocalDate,
    val endDate: LocalDate,
)
