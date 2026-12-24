package com.vertyll.veds.projectmanagement.task.application.dto

import java.time.LocalDate
import java.util.UUID

data class ProjectTimeFilter(
    val from: LocalDate,
    val to: LocalDate,
    val authorId: UUID? = null,
)
