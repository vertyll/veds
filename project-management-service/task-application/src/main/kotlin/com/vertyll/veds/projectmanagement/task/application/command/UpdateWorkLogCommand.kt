package com.vertyll.veds.projectmanagement.task.application.command

import java.time.LocalDate

data class UpdateWorkLogCommand(
    val minutes: Int,
    val workedOn: LocalDate,
    val description: String? = null,
    val hidden: Boolean = false,
)
