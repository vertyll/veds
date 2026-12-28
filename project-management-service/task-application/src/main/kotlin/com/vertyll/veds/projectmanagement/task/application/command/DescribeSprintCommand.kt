package com.vertyll.veds.projectmanagement.task.application.command

import java.time.LocalDate

data class DescribeSprintCommand(
    val name: String,
    val goal: String?,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
)
