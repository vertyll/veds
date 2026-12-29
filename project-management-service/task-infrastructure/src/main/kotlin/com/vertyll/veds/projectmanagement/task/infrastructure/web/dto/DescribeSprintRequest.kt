package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.DescribeSprintCommand
import com.vertyll.veds.shared.web.http.trimmedOrNull
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDate

data class DescribeSprintRequest(
    @field:NotBlank(message = "validation.task.sprint.nameRequired")
    @field:Size(max = 255, message = "validation.task.sprint.nameTooLong")
    val name: String = "",
    val goal: String? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
) {
    @AssertTrue(message = "validation.task.sprint.datesInOrder")
    fun isInOrder(): Boolean = startDate == null || endDate == null || !endDate.isBefore(startDate)

    fun toCommand(): DescribeSprintCommand =
        DescribeSprintCommand(
            name = name.trim(),
            goal = goal.trimmedOrNull(),
            startDate = startDate,
            endDate = endDate,
        )
}
