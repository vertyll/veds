package com.vertyll.veds.projectmanagement.task.application.dto

import java.time.LocalDate

data class BurndownDay(
    val date: LocalDate,
    val remainingPoints: Int?,
    val remainingTasks: Int?,
)
