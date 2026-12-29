package com.vertyll.veds.projectmanagement.project.infrastructure.web.controller

import com.vertyll.veds.projectmanagement.project.application.dto.ListResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectStatusFormResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectStatusResponse
import com.vertyll.veds.projectmanagement.project.application.port.inbound.command.ProjectStatusCommandUseCase
import com.vertyll.veds.projectmanagement.project.application.port.inbound.query.ProjectStatusQueryUseCase
import com.vertyll.veds.projectmanagement.project.infrastructure.web.dto.CreateProjectStatusRequest
import com.vertyll.veds.projectmanagement.project.infrastructure.web.dto.ReorderStatusesRequest
import com.vertyll.veds.projectmanagement.project.infrastructure.web.dto.UpdateProjectStatusRequest
import com.vertyll.veds.projectmanagement.project.infrastructure.web.security.CurrentUser
import com.vertyll.veds.shared.web.http.ETagUtils
import com.vertyll.veds.shared.web.security.AuthorizedInUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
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
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.Locale
import java.util.UUID

@RestController
@RequestMapping("/projects/{projectId}/statuses")
@Tag(name = "Project statuses", description = "Workflow status management within a project")
@AuthorizedInUseCase("ProjectAuthorizationService — a status is reachable only through its project")
internal class ProjectStatusController(
    private val statusServiceCommands: ProjectStatusCommandUseCase,
    private val statusServiceQueries: ProjectStatusQueryUseCase,
) {
    @GetMapping
    @Operation(summary = "List statuses of a project")
    fun getStatuses(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        locale: Locale,
    ): ResponseEntity<ListResponse<ProjectStatusResponse>> {
        val statuses =
            statusServiceQueries.getStatuses(
                projectId = projectId,
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
            )
        return ResponseEntity.ok(ListResponse(statuses))
    }

    @PostMapping
    @Operation(summary = "Create a status in a project")
    @ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun createStatus(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody
        request: CreateProjectStatusRequest,
        locale: Locale,
    ): ResponseEntity<ProjectStatusFormResponse> {
        val status =
            statusServiceCommands.createStatus(
                projectId = projectId,
                command = request.toCommand(),
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
            )
        return ResponseEntity.status(HttpStatus.CREATED).body(status)
    }

    // Each request parameter is bound and documented on its own, as the endpoint's contract.
    @PutMapping("/{statusId}")
    @Operation(summary = "Update a status")
    @Suppress("LongParameterList")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun updateStatus(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable statusId: UUID,
        @Valid @RequestBody
        request: UpdateProjectStatusRequest,
        locale: Locale,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<ProjectStatusFormResponse> {
        val status =
            statusServiceCommands.updateStatus(
                projectId = projectId,
                statusId = statusId,
                command = request.toCommand(),
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return ResponseEntity.ok(status)
    }

    @PutMapping("/order")
    @Operation(summary = "Put the statuses of a project in order")
    @ApiResponse(responseCode = "204", description = "No Content")
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun reorderStatuses(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody
        request: ReorderStatusesRequest,
    ): ResponseEntity<Any> {
        statusServiceCommands.reorderStatuses(projectId, request.toCommand(), CurrentUser.idOf(jwt))
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/{statusId}")
    @Operation(summary = "Delete a status")
    @ApiResponse(responseCode = "204", description = "No Content")
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun deleteStatus(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable statusId: UUID,
    ): ResponseEntity<Any> {
        statusServiceCommands.deleteStatus(projectId, statusId, CurrentUser.idOf(jwt))
        return ResponseEntity.noContent().build()
    }
}
