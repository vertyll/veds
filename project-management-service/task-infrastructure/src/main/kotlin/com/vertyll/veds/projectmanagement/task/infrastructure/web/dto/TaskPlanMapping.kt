package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPlan
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.sharederror.ApiException
import java.time.LocalDate
import java.util.UUID

// The fields of a plan stand on their own in a request, beside the others of a task.
@Suppress("LongParameterList")
internal fun taskPlanOf(
    type: TaskType,
    epicId: UUID?,
    sprintId: UUID?,
    storyPoints: Int?,
    estimateMinutes: Int?,
    dueDate: LocalDate?,
): TaskPlan {
    if (type == TaskType.EPIC && (epicId != null || sprintId != null)) {
        throw ApiException(TaskError.EPIC_STANDS_ALONE)
    }
    return TaskPlan(
        type = type,
        epicId = epicId,
        sprintId = sprintId,
        storyPoints = storyPoints,
        estimateMinutes = estimateMinutes,
        dueDate = dueDate,
    )
}
