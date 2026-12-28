package com.vertyll.veds.projectmanagement.task.application.command

import java.time.LocalDate

data class LogWorkCommand(
    val minutes: Int,
    val workDate: LocalDate,
    val description: String? = null,
    val hidden: Boolean = false,
)
