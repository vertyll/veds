package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import java.time.Duration

internal class WholeMinutesValidator : ConstraintValidator<WholeMinutes, Duration> {
    override fun isValid(
        duration: Duration?,
        context: ConstraintValidatorContext,
    ): Boolean = duration == null || duration == Duration.ofMinutes(duration.toMinutes())
}
