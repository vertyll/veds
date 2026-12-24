package com.vertyll.veds.projectmanagement.task.domain.model

import java.time.LocalDate
import java.util.UUID

/** Where a task belongs in the plan of its project, and how much work it is thought to be. */
data class TaskPlan(
    val type: TaskType = TaskType.TASK,
    val epicId: UUID? = null,
    val sprintId: UUID? = null,
    val storyPoints: Int? = null,
    val estimateMinutes: Int? = null,
    val dueDate: LocalDate? = null,
) {
    val isEpic: Boolean
        get() = type == TaskType.EPIC

    init {
        require(!isEpic || (epicId == null && sprintId == null)) { "an epic belongs to no other epic and to no sprint" }
        require(storyPoints == null || storyPoints >= 0) { "story points must not be negative" }
        require(estimateMinutes == null || estimateMinutes >= 0) { "estimated time must not be negative" }
    }
}
