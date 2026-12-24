package com.vertyll.veds.projectmanagement.task.infrastructure.web.controller

import com.vertyll.veds.projectmanagement.task.application.port.inbound.command.TaskLinkCommandUseCase
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.LinkTasksRequest
import com.vertyll.veds.projectmanagement.task.infrastructure.web.security.CurrentUser
import com.vertyll.veds.shared.web.security.AuthorizedInUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/tasks")
@Tag(name = "Task links", description = "How tasks relate to each other")
@AuthorizedInUseCase("TaskAuthorizationService — a link is reachable only through a task the caller may see")
internal class TaskLinkController(
    private val linkCommands: TaskLinkCommandUseCase,
) {
    @PostMapping("/{taskId}/links")
    @Operation(summary = "Link a task to another of its project")
    fun linkTasks(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable taskId: UUID,
        @Valid @RequestBody
        request: LinkTasksRequest,
    ): ResponseEntity<Any> {
        linkCommands.linkTasks(taskId, request.toCommand(), CurrentUser.idOf(jwt))
        return ResponseEntity.status(HttpStatus.CREATED).build()
    }

    @DeleteMapping("/links/{linkId}")
    @Operation(summary = "Remove a link between two tasks")
    fun unlinkTasks(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable linkId: UUID,
    ): ResponseEntity<Any> {
        linkCommands.unlinkTasks(linkId, CurrentUser.idOf(jwt))
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build()
    }
}
