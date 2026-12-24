package com.vertyll.veds.projectmanagement.task.application.dto

/** The unfinished work of one person, or of nobody. */
data class AssigneeLoad(
    val user: TaskUserView?,
    val openTasks: Int,
    val openPoints: Int,
)
