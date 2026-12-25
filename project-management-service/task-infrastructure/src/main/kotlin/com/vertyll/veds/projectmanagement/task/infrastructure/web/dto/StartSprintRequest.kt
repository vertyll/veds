package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.StartSprintCommand
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotNull
import java.time.LocalDate

data class StartSprintRequest(
    @field:NotNull(message = "validation.task.sprint.datesRequired")
    val startsOn: LocalDate? = null,
    @field:NotNull(message = "validation.task.sprint.datesRequired")
    val endsOn: LocalDate? = null,
) {
    @AssertTrue(message = "validation.task.sprint.datesInOrder")
    fun isInOrder(): Boolean = startsOn == null || endsOn == null || !endsOn.isBefore(startsOn)

    fun toCommand(): StartSprintCommand = StartSprintCommand(startsOn = requireNotNull(startsOn), endsOn = requireNotNull(endsOn))
}
