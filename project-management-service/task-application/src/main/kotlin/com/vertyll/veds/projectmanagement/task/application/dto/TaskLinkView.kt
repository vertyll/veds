package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskLinkType
import java.util.UUID

/** A link seen from one of its two tasks: [outward] when that task is the link's source. */
data class TaskLinkView(
    val id: UUID,
    val type: TaskLinkType,
    val outward: Boolean,
    val task: TaskReferenceView,
)
