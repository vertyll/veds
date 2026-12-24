package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission

data class TaskDetailsResponse(
    val task: TaskResponse,
    val statusName: String?,
    val statusColor: String?,
    val epic: TaskReferenceView?,
    val sprint: SprintResponse?,
    val links: List<TaskLinkView>,
    val categories: List<TaskCategoryView>,
    val assignees: List<TaskUserView>,
    val createdBy: TaskUserView?,
    val comments: List<TaskCommentResponse>,
    val permissions: Set<TaskPermission>,
    val hiddenWorkLogEnabled: Boolean,
)
