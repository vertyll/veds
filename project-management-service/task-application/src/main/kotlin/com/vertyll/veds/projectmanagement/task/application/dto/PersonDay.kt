package com.vertyll.veds.projectmanagement.task.application.dto

import java.time.Duration
import java.time.LocalDate

data class PersonDay(
    val author: TaskUserView,
    val workDate: LocalDate,
    val duration: Duration,
)
