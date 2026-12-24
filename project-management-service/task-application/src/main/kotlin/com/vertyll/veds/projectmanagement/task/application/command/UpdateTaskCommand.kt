package com.vertyll.veds.projectmanagement.task.application.command

import com.vertyll.veds.projectmanagement.task.domain.model.TaskPlan
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import java.util.UUID

data class UpdateTaskCommand(
    val name: String,
    val description: String?,
    val priority: TaskPriority,
    val plan: TaskPlan,
    val statusId: UUID?,
    val categoryIds: Set<UUID>,
    val assigneeIds: Set<UUID>,
    val accessRoleId: UUID?,
    val attachmentIds: Set<UUID>,
)
