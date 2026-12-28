package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.StartSprintCommand
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotNull
import java.time.LocalDate

data class StartSprintRequest(
    @field:NotNull(message = "validation.task.sprint.datesRequired")
    val startDate: LocalDate? = null,
    @field:NotNull(message = "validation.task.sprint.datesRequired")
    val endDate: LocalDate? = null,
) {
    @AssertTrue(message = "validation.task.sprint.datesInOrder")
    fun isInOrder(): Boolean = startDate == null || endDate == null || !endDate.isBefore(startDate)

    fun toCommand(): StartSprintCommand = StartSprintCommand(startDate = requireNotNull(startDate), endDate = requireNotNull(endDate))
}
