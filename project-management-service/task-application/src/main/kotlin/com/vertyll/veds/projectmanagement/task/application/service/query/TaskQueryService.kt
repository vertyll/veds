package com.vertyll.veds.projectmanagement.task.application.service.query

import com.vertyll.veds.projectmanagement.task.application.dto.AssignedTaskResponse
import com.vertyll.veds.projectmanagement.task.application.dto.PagedResponse
import com.vertyll.veds.projectmanagement.task.application.dto.PaginationMeta
import com.vertyll.veds.projectmanagement.task.application.dto.SprintResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskCategoryView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskDetailsResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskListItemResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskSearchParams
import com.vertyll.veds.projectmanagement.task.application.dto.TaskUserView
import com.vertyll.veds.projectmanagement.task.application.port.inbound.query.TaskQueryUseCase
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskQueryPort
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.ProjectRef
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSearchCriteria
import com.vertyll.veds.projectmanagement.task.domain.repository.ProjectDirectoryRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.SprintRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.UserDirectoryRepository
import com.vertyll.veds.sharederror.ApiException
import java.util.UUID

class TaskQueryService(
    private val queryPort: TaskQueryPort,
    private val projectDirectory: ProjectDirectoryRepository,
    private val userDirectory: UserDirectoryRepository,
    private val sprintRepository: SprintRepository,
    private val authorization: TaskAuthorizationService,
) : TaskQueryUseCase {
    override fun searchTasks(
        projectId: UUID,
        params: TaskSearchParams,
        actorId: UUID,
        language: LanguageTag,
    ): PagedResponse<TaskListItemResponse> {
        authorization.requireProjectPermission(projectId, actorId, TaskPermission.VIEW_TASKS)

        val criteria =
            TaskSearchCriteria(
                projectId = projectId,
                reader = authorization.readerOf(projectId, actorId),
                searchTerm = params.searchTerm?.takeIf { it.isNotBlank() },
                statusId = params.statusId,
                categoryId = params.categoryId,
                assigneeId = params.assigneeId,
                priority = params.priority,
                type = params.type,
                epicId = params.epicId,
                sprintId = params.sprintId,
                unplanned = params.unplanned,
                completedSince = params.completedSince,
                onlyActive = params.onlyActive,
                sortBy = params.sortBy,
                sortDescending = params.sortDescending,
            )

        val page = queryPort.searchTasks(criteria, PageRequest(page = params.page, size = params.size), language)

        return PagedResponse(
            items = page.content,
            pagination = PaginationMeta.of(page),
        )
    }

    override fun getTaskDetails(
        taskId: UUID,
        actorId: UUID,
        language: LanguageTag,
    ): TaskDetailsResponse {
        val task = authorization.requireTaskPermission(taskId, actorId, TaskPermission.VIEW_TASKS)

        val categories =
            projectDirectory
                .findCategories(task.projectId)
                .filter { it.categoryId in task.categoryIds }
                .map { ref ->
                    val resolved = ref.resolve(language)
                    TaskCategoryView(
                        id = ref.categoryId,
                        name = resolved.name,
                        nameLanguage = resolved.language,
                        color = ref.color,
                    )
                }

        val status =
            task.statusId?.let { statusId ->
                projectDirectory.findStatuses(task.projectId).firstOrNull { it.statusId == statusId }
            }

        val people = userDirectory.findAllByIds(task.assigneeIds + task.createdBy).associateBy { it.userId }
        val toView = { userId: UUID ->
            people[userId]?.let { TaskUserView(id = it.userId, displayName = it.displayName, avatarFileId = it.avatarFileId) }
        }
        val assignees = task.assigneeIds.mapNotNull(toView)
        val reader = authorization.readerOf(task.projectId, actorId)

        return TaskDetailsResponse(
            task = TaskResponse.from(task),
            statusName = status?.resolve(language)?.name,
            statusColor = status?.color,
            epic = task.plan.epicId?.let { queryPort.findReferences(setOf(it), reader).firstOrNull() },
            sprint =
                task.plan.sprintId
                    ?.let { sprintRepository.findById(it) }
                    ?.let(SprintResponse::from),
            links = queryPort.findLinks(taskId, reader),
            categories = categories,
            assignees = assignees,
            createdBy = toView(task.createdBy),
            comments = queryPort.findComments(taskId, reader),
            permissions = authorization.effectivePermissions(task.projectId, actorId),
            hiddenWorkLogEnabled = projectOf(task.projectId).hiddenWorkLogEnabled,
        )
    }

    override fun getAssignedTasks(
        actorId: UUID,
        page: Int,
        size: Int,
        language: LanguageTag,
    ): PagedResponse<AssignedTaskResponse> {
        val projects =
            queryPort
                .findProjectsWithOpenTasksOf(actorId)
                .mapNotNull(projectDirectory::findProject)
                .filter { it.isActive && TaskPermission.VIEW_TASKS in authorization.effectivePermissions(it.projectId, actorId) }
                .associateBy { it.projectId }
        val found = queryPort.findOpenTasksOf(actorId, projects.keys, PageRequest(page = page, size = size))
        val statuses =
            found.content
                .mapTo(mutableSetOf()) { it.projectId }
                .flatMap(projectDirectory::findStatuses)
                .associateBy { it.statusId }

        return PagedResponse(
            items =
                found.content.map { (projectId, task) ->
                    val status = statuses[task.statusId]
                    val statusLabel = status?.resolve(language)
                    AssignedTaskResponse(
                        task = task.reference,
                        projectId = projectId,
                        projectName = projects.getValue(projectId).name,
                        priority = task.priority,
                        dueDate = task.dueDate,
                        statusName = statusLabel?.name,
                        statusNameLanguage = statusLabel?.language,
                        statusColor = status?.color,
                    )
                },
            pagination = PaginationMeta.of(found),
        )
    }

    override fun getEffectivePermissions(
        projectId: UUID,
        actorId: UUID,
    ): Set<TaskPermission> = authorization.effectivePermissions(projectId, actorId)

    private fun projectOf(projectId: UUID): ProjectRef =
        projectDirectory.findProject(projectId)
            ?: throw ApiException(TaskError.PROJECT_NOT_KNOWN, mapOf("projectId" to projectId.toString()))
}
