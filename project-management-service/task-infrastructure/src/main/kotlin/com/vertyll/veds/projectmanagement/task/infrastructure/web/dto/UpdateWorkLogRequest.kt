package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.command.UpdateWorkLogCommand
import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogEntry
import com.vertyll.veds.shared.web.http.trimmedOrNull
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import org.hibernate.validator.constraints.time.DurationMax
import org.hibernate.validator.constraints.time.DurationMin
import java.time.Duration
import java.time.LocalDate

data class UpdateWorkLogRequest(
    @field:NotNull(message = "validation.task.workLog.durationPositive")
    @field:DurationMin(minutes = 1, message = "validation.task.workLog.durationPositive")
    @field:DurationMax(minutes = WorkLogEntry.MAX_MINUTES_PER_ENTRY.toLong(), message = "validation.task.workLog.durationTooLarge")
    @field:WholeMinutes
    val duration: Duration? = null,
    @field:NotNull(message = "validation.task.workLog.workDateRequired")
    val workDate: LocalDate? = null,
    @field:Size(max = 500, message = "validation.task.workLog.descriptionTooLong")
    val description: String? = null,
    val hidden: Boolean = false,
) {
    fun toCommand(): UpdateWorkLogCommand =
        UpdateWorkLogCommand(
            minutes = requireNotNull(duration).toMinutes().toInt(),
            workDate = requireNotNull(workDate),
            description = description.trimmedOrNull(),
            hidden = hidden,
        )
}
