package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import jakarta.validation.Constraint
import jakarta.validation.Payload
import kotlin.reflect.KClass

/** A duration of minutes with no seconds left over, as time is kept by the minute. */
@Target(AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [WholeMinutesValidator::class])
annotation class WholeMinutes(
    val message: String = "validation.task.durationInMinutes",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)
