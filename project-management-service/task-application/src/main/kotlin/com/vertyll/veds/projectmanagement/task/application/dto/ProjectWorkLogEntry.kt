package com.vertyll.veds.projectmanagement.task.application.dto

data class ProjectWorkLogEntry(
    val task: TaskReferenceView,
    val entry: WorkLogEntryResponse,
)
