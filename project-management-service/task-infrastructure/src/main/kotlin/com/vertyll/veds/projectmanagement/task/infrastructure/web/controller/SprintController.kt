package com.vertyll.veds.projectmanagement.task.infrastructure.web.controller

import com.vertyll.veds.projectmanagement.task.application.dto.ListResponse
import com.vertyll.veds.projectmanagement.task.application.dto.SprintBurndownResponse
import com.vertyll.veds.projectmanagement.task.application.dto.SprintResponse
import com.vertyll.veds.projectmanagement.task.application.port.inbound.command.SprintCommandUseCase
import com.vertyll.veds.projectmanagement.task.application.port.inbound.query.SprintQueryUseCase
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.CompleteSprintRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.DescribeSprintRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.StartSprintRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.security.CurrentUser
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
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@Tag(name = "Sprints", description = "Planning and running sprints")
@AuthorizedInUseCase("TaskAuthorizationService — a sprint is reachable only through its project")
internal class SprintController(
    private val sprintCommands: SprintCommandUseCase,
    private val sprintQueries: SprintQueryUseCase,
) {
    @GetMapping("/projects/{projectId}/sprints")
    @Operation(summary = "List the sprints of a project")
    fun getSprints(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
    ): ResponseEntity<ListResponse<SprintResponse>> =
        ResponseEntity.ok(ListResponse(sprintQueries.getSprints(projectId, CurrentUser.idOf(jwt))))

    @PostMapping("/projects/{projectId}/sprints")
    @Operation(summary = "Plan a sprint")
    @ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun createSprint(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody
        request: DescribeSprintRequest,
    ): ResponseEntity<SprintResponse> {
        val sprint = sprintCommands.createSprint(projectId, request.toCommand(), CurrentUser.idOf(jwt))
        return ResponseEntity.status(HttpStatus.CREATED).body(sprint)
    }

    @PutMapping("/sprints/{sprintId}")
    @Operation(summary = "Change the name, goal and dates of a sprint")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun updateSprint(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable sprintId: UUID,
        @Valid @RequestBody
        request: DescribeSprintRequest,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<SprintResponse> {
        val sprint =
            sprintCommands.updateSprint(
                sprintId = sprintId,
                command = request.toCommand(),
                actorId = CurrentUser.idOf(jwt),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return ResponseEntity.ok(sprint)
    }

    @PutMapping("/sprints/{sprintId}/activation")
    @Operation(summary = "Start a planned sprint")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived, the sprint is not planned, or another one is running.")
    fun startSprint(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable sprintId: UUID,
        @Valid @RequestBody
        request: StartSprintRequest,
    ): ResponseEntity<SprintResponse> = ResponseEntity.ok(sprintCommands.startSprint(sprintId, request.toCommand(), CurrentUser.idOf(jwt)))

    @PutMapping("/sprints/{sprintId}/completion")
    @Operation(summary = "Complete the running sprint and move its unfinished tasks on")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived, the sprint is not running, or the next one is completed.")
    fun completeSprint(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable sprintId: UUID,
        @Valid @RequestBody
        request: CompleteSprintRequest,
    ): ResponseEntity<SprintResponse> =
        ResponseEntity.ok(sprintCommands.completeSprint(sprintId, request.toCommand(), CurrentUser.idOf(jwt)))

    @DeleteMapping("/sprints/{sprintId}")
    @Operation(summary = "Delete a planned sprint; its tasks return to the backlog")
    @ApiResponse(responseCode = "204", description = "No Content")
    @ApiResponse(responseCode = "409", description = "The project is archived, or the sprint has started.")
    fun deleteSprint(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable sprintId: UUID,
    ): ResponseEntity<Any> {
        sprintCommands.deleteSprint(sprintId, CurrentUser.idOf(jwt))
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/sprints/{sprintId}/burndown")
    @Operation(summary = "Get what was left of a sprint at the end of each day")
    fun getBurndown(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable sprintId: UUID,
    ): ResponseEntity<SprintBurndownResponse> = ResponseEntity.ok(sprintQueries.getBurndown(sprintId, CurrentUser.idOf(jwt)))
}
