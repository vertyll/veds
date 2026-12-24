package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.DescribeSprintCommand
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDate

data class DescribeSprintRequest(
    @field:NotBlank(message = "validation.task.sprint.name_required")
    @field:Size(max = 255, message = "validation.task.sprint.name_too_long")
    val name: String = "",
    val goal: String? = null,
    val startsOn: LocalDate? = null,
    val endsOn: LocalDate? = null,
) {
    @AssertTrue(message = "validation.task.sprint.dates_in_order")
    fun isInOrder(): Boolean = startsOn == null || endsOn == null || !endsOn.isBefore(startsOn)

    fun toCommand(): DescribeSprintCommand =
        DescribeSprintCommand(
            name = name.trim(),
            goal = goal?.trim()?.takeIf { it.isNotEmpty() },
            startsOn = startsOn,
            endsOn = endsOn,
        )
}
