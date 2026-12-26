package com.vertyll.veds.projectmanagement.task.application.port.inbound.query

import com.vertyll.veds.projectmanagement.task.application.dto.AssignedTaskResponse
import com.vertyll.veds.projectmanagement.task.application.dto.PagedResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskDetailsResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskListItemResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskSearchParams
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import java.util.UUID

interface TaskQueryUseCase {
    fun searchTasks(
        projectId: UUID,
        params: TaskSearchParams,
        actorId: UUID,
        language: LanguageTag,
    ): PagedResponse<TaskListItemResponse>

    fun getTaskDetails(
        taskId: UUID,
        actorId: UUID,
        language: LanguageTag,
    ): TaskDetailsResponse

    fun getAssignedTasks(
        actorId: UUID,
        pageRequest: PageRequest,
        language: LanguageTag,
    ): PagedResponse<AssignedTaskResponse>

    fun getEffectivePermissions(
        projectId: UUID,
        actorId: UUID,
    ): Set<TaskPermission>
}
