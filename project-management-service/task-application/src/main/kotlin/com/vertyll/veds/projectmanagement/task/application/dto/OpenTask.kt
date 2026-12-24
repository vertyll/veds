package com.vertyll.veds.projectmanagement.task.application.dto

import java.util.UUID

/** An unfinished task and the project it is in. */
data class OpenTask(
    val projectId: UUID,
    val task: ReportedTask,
)
