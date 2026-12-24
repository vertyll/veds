package com.vertyll.veds.projectmanagement.task.application.dto

import java.time.LocalDate

data class EpicProgress(
    val epic: TaskReferenceView,
    val dueDate: LocalDate?,
    val tasks: Int,
    val completedTasks: Int,
    val points: Int,
    val completedPoints: Int,
)
