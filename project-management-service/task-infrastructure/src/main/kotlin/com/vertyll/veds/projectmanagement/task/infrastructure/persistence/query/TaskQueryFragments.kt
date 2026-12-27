package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.task.application.dto.ReportedTask
import com.vertyll.veds.projectmanagement.task.application.dto.TaskReferenceView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskUserView
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskReader
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.shared.web.paging.Keyset
import jakarta.persistence.TypedQuery
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Lists a task restricted to a role only for its creator, its assignees and whoever may see restricted tasks. */
internal const val READABLE_TASK =
    "(:seesRestricted = TRUE OR t.accessRoleId IS NULL OR t.createdBy = :readerId OR :readerId MEMBER OF t.assigneeIds)"

internal fun <T> TypedQuery<T>.readBy(reader: TaskReader): TypedQuery<T> =
    setParameter("seesRestricted", reader.seesRestricted).setParameter("readerId", reader.userId)

/** The columns [toReportedTask] reads, in its order. */
internal const val REPORTED_TASK_COLUMNS =
    "t.id, t.number, t.name, t.type, t.completedAt, t.priority, t.statusId, t.epicId, t.storyPoints, " +
        "t.estimateMinutes, t.workedMinutes, t.dueDate, t.createdAt, t.projectId"

internal const val REPORTED_TASK_PROJECT_ID = 13

/** Reads a task's id, number, name, type and time of completion from the row's first columns. */
internal fun Array<Any>.toReference(): TaskReferenceView =
    TaskReferenceView(
        id = this[0] as UUID,
        number = this[1] as Int,
        name = this[2] as String,
        type = this[3] as TaskType,
        completed = this[4] as Instant? != null,
    )

internal fun Array<Any>.toReportedTask(assignees: List<TaskUserView>): ReportedTask =
    ReportedTask(
        reference = toReference(),
        priority = this[5] as TaskPriority,
        statusId = this[6] as UUID?,
        epicId = this[7] as UUID?,
        storyPoints = this[8] as Int? ?: 0,
        estimateMinutes = this[9] as Int? ?: 0,
        workedMinutes = this[10] as Int,
        dueDate = this[11] as LocalDate?,
        createdAt = this[12] as Instant,
        completedAt = this[4] as Instant?,
        assignees = assignees,
    )

/** The order of a work log, in the tasks' and in the project's register. */
internal val NEWEST_WORK_FIRST =
    Keyset(
        Keyset.Field(name = "workedOn", expression = "e.workedOn", descending = true),
        Keyset.Field(name = "createdAt", expression = "e.createdAt", descending = true),
        Keyset.Field(name = "id", expression = "e.id"),
    )
