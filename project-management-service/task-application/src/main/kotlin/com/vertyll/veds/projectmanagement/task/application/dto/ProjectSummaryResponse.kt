package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import java.time.Duration

/** How a project stands. An epic groups work and is not counted as work itself. */
data class ProjectSummaryResponse(
    val total: Int,
    val completed: Int,
    val overdue: Int,
    val totalPoints: Int,
    val completedPoints: Int,
    val estimatedDuration: Duration,
    val workedDuration: Duration,
    val byStatus: List<StatusCount>,
    val byPriority: Map<TaskPriority, Int>,
    val byType: Map<TaskType, Int>,
    val byAssignee: List<AssigneeLoad>,
    val epics: List<EpicProgress>,
    val weeks: List<WeekFlow>,
)
