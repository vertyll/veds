package com.vertyll.veds.projectmanagement.task.infrastructure.web.controller

import com.vertyll.veds.projectmanagement.task.application.dto.AssignedTaskResponse
import com.vertyll.veds.projectmanagement.task.application.dto.ListResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskDetailsResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskListItemResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskSearchParams
import com.vertyll.veds.projectmanagement.task.application.port.inbound.command.TaskCommandUseCase
import com.vertyll.veds.projectmanagement.task.application.port.inbound.query.TaskQueryUseCase
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSortField
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSortOrder
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.ArchiveTasksRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.ChangeTaskAssigneesRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.ChangeTaskStatusRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.CreateTaskRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.PlaceTaskRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.UpdateTaskRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.security.CurrentUser
import com.vertyll.veds.shared.web.http.ETagUtils
import com.vertyll.veds.shared.web.http.SortQuery
import com.vertyll.veds.shared.web.paging.PageQuery
import com.vertyll.veds.shared.web.paging.PagedResponse
import com.vertyll.veds.shared.web.paging.PublicAddress
import com.vertyll.veds.shared.web.paging.TotalCount
import com.vertyll.veds.shared.web.security.AuthorizedInUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.headers.Header
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.util.Locale
import java.util.UUID

@RestController
@Tag(name = "Tasks", description = "Task management APIs")
@AuthorizedInUseCase("TaskAuthorizationService — the decision needs project membership and the task's own state")
internal class TaskController(
    private val taskCommands: TaskCommandUseCase,
    private val taskQueries: TaskQueryUseCase,
    private val address: PublicAddress,
) {
    // Each request parameter is bound and documented on its own, as the endpoint's contract.
    @GetMapping("/projects/{projectId}/tasks")
    @Operation(summary = "List tasks in a project")
    @Suppress("LongParameterList")
    fun getTasks(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @RequestParam(required = false) q: String?,
        @RequestParam("status_id", required = false) statusId: UUID?,
        @RequestParam("category_id", required = false) categoryId: UUID?,
        @RequestParam("assignee_id", required = false) assigneeId: UUID?,
        @RequestParam(required = false) priority: TaskPriority?,
        @RequestParam(required = false) type: TaskType?,
        @RequestParam("epic_id", required = false) epicId: UUID?,
        @RequestParam("sprint_id", required = false) sprintId: UUID?,
        @RequestParam(defaultValue = "false") unplanned: Boolean,
        @RequestParam("completed_since", required = false) completedSince: Instant?,
        @RequestParam("only_active", defaultValue = "true") onlyActive: Boolean,
        @Parameter(description = "The fields to sort by, such as `-priority,due_date`") @RequestParam(required = false) sort: String?,
        @Valid @ParameterObject page: PageQuery,
        @RequestHeader(TotalCount.PREFER, required = false) prefer: String?,
        locale: Locale,
    ): ResponseEntity<PagedResponse<TaskListItemResponse>> {
        val params =
            TaskSearchParams(
                searchTerm = q,
                statusId = statusId,
                categoryId = categoryId,
                assigneeId = assigneeId,
                priority = priority,
                type = type,
                epicId = epicId,
                sprintId = sprintId,
                unplanned = unplanned,
                completedSince = completedSince,
                onlyActive = onlyActive,
                sort = SortQuery.parse<TaskSortField>(sort).map { TaskSortOrder(it.field, it.descending) },
                page = page.toPageRequest(prefer),
            )
        val tasks =
            taskQueries.searchTasks(
                projectId = projectId,
                params = params,
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
            )
        return ResponseEntity.ok(PagedResponse.of(tasks))
    }

    @PostMapping("/projects/{projectId}/tasks")
    @Operation(summary = "Create a task in a project")
    @ApiResponse(
        responseCode = "201",
        description = "Created",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.LOCATION, ref = "#/components/headers/Location")],
    )
    @ApiResponse(responseCode = "409", description = "The project is archived, or the sprint is completed.")
    fun createTask(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody
        request: CreateTaskRequest,
    ): ResponseEntity<TaskResponse> {
        val task = taskCommands.createTask(request.toCommand(projectId), CurrentUser.actorOf(jwt))
        return ResponseEntity.created(address.of("tasks", task.id)).body(task)
    }

    @GetMapping("/tasks/assigned-to-me")
    @Operation(summary = "List the caller's unfinished tasks in every project")
    fun getAssignedTasks(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @ParameterObject page: PageQuery,
        @RequestHeader(TotalCount.PREFER, required = false) prefer: String?,
        locale: Locale,
    ): ResponseEntity<PagedResponse<AssignedTaskResponse>> =
        ResponseEntity.ok(
            PagedResponse.of(
                taskQueries.getAssignedTasks(CurrentUser.idOf(jwt), page.toPageRequest(prefer), CurrentUser.languageOf(locale)),
            ),
        )

    @GetMapping("/tasks/{taskId}")
    @Operation(summary = "Get a task with comments, labels and the caller's permissions")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")],
    )
    fun getTask(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        locale: Locale,
    ): ResponseEntity<TaskDetailsResponse> {
        val details =
            taskQueries.getTaskDetails(
                taskId = taskId,
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
            )
        return withETag(details, details.task.version)
    }

    @PutMapping("/tasks/{taskId}")
    @Operation(summary = "Update a task")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")],
    )
    @ApiResponse(responseCode = "409", description = "The project or the task is archived, or the sprint is completed.")
    fun updateTask(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        @Valid @RequestBody
        request: UpdateTaskRequest,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<TaskResponse> {
        val task =
            taskCommands.updateTask(
                taskId = taskId,
                command = request.toCommand(),
                actor = CurrentUser.actorOf(jwt),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return withETag(task, task.version)
    }

    @PutMapping("/tasks/{taskId}/status")
    @Operation(summary = "Move a task to another status")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")],
    )
    @ApiResponse(responseCode = "409", description = "The project or the task is archived.")
    fun changeStatus(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        @Valid @RequestBody
        request: ChangeTaskStatusRequest,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<TaskResponse> {
        val task =
            taskCommands.changeStatus(
                taskId = taskId,
                command = request.toCommand(),
                actor = CurrentUser.actorOf(jwt),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return withETag(task, task.version)
    }

    @PutMapping("/tasks/{taskId}/assignees")
    @Operation(summary = "Replace the people a task is assigned to")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")],
    )
    @ApiResponse(responseCode = "409", description = "The project or the task is archived.")
    fun changeAssignees(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        @Valid @RequestBody
        request: ChangeTaskAssigneesRequest,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<TaskResponse> {
        val task =
            taskCommands.changeAssignees(
                taskId = taskId,
                command = request.toCommand(),
                actor = CurrentUser.actorOf(jwt),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return withETag(task, task.version)
    }

    @PutMapping("/tasks/{taskId}/placement")
    @Operation(summary = "Put a task in a status and a sprint, before another task or last")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")],
    )
    @ApiResponse(responseCode = "409", description = "The project or the task is archived, or the sprint is completed.")
    fun placeTask(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        @Valid @RequestBody
        request: PlaceTaskRequest,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<TaskResponse> {
        val task =
            taskCommands.placeTask(
                taskId = taskId,
                command = request.toCommand(),
                actor = CurrentUser.actorOf(jwt),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return withETag(task, task.version)
    }

    @DeleteMapping("/tasks/{taskId}")
    @Operation(summary = "Archive a task")
    @ApiResponse(responseCode = "204", description = "No Content")
    @ApiResponse(responseCode = "409", description = "The project or the task is archived.")
    fun archiveTask(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<Any> {
        taskCommands.archiveTask(
            taskId = taskId,
            actor = CurrentUser.actorOf(jwt),
            version = ETagUtils.parseIfMatchToVersion(ifMatch),
        )
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/tasks/archivals")
    @Operation(summary = "Archive several tasks, all of them or none")
    @ApiResponse(responseCode = "204", description = "No Content")
    @ApiResponse(responseCode = "409", description = "The project or the task is archived.")
    fun archiveTasks(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody
        request: ArchiveTasksRequest,
    ): ResponseEntity<Any> {
        taskCommands.archiveTasks(request.toCommand(), CurrentUser.actorOf(jwt))
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/projects/{projectId}/task-permissions")
    @Operation(summary = "Get the caller's effective task permissions in a project")
    fun getPermissions(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
    ): ResponseEntity<ListResponse<TaskPermission>> {
        val permissions = taskQueries.getEffectivePermissions(projectId, CurrentUser.idOf(jwt))
        return ResponseEntity.ok(ListResponse(permissions.toList()))
    }

    private fun <T : Any> withETag(
        body: T,
        version: Long?,
    ): ResponseEntity<T> {
        val etag = ETagUtils.buildWeakETag(version) ?: return ResponseEntity.ok(body)
        return ResponseEntity.ok().eTag(etag).body(body)
    }
}
