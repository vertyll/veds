package com.vertyll.veds.projectmanagement.task.application.command

import com.vertyll.veds.projectmanagement.task.domain.model.TaskLinkType
import java.util.UUID

data class LinkTasksCommand(
    val targetTaskId: UUID,
    val type: TaskLinkType,
)
