package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.StartSprintCommand
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotNull
import java.time.LocalDate

data class StartSprintRequest(
    @field:NotNull(message = "validation.task.sprint.dates_required")
    val startsOn: LocalDate? = null,
    @field:NotNull(message = "validation.task.sprint.dates_required")
    val endsOn: LocalDate? = null,
) {
    @AssertTrue(message = "validation.task.sprint.dates_in_order")
    fun isInOrder(): Boolean = startsOn == null || endsOn == null || !endsOn.isBefore(startsOn)

    fun toCommand(): StartSprintCommand = StartSprintCommand(startsOn = requireNotNull(startsOn), endsOn = requireNotNull(endsOn))
}
