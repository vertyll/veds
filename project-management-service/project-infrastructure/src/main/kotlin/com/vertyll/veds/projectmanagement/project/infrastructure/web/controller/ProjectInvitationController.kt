package com.vertyll.veds.projectmanagement.project.infrastructure.web.controller

import com.vertyll.veds.projectmanagement.project.application.dto.ListResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectInvitationResponse
import com.vertyll.veds.projectmanagement.project.application.port.inbound.command.ProjectInvitationCommandUseCase
import com.vertyll.veds.projectmanagement.project.application.port.inbound.query.ProjectInvitationQueryUseCase
import com.vertyll.veds.projectmanagement.project.infrastructure.web.dto.InviteMemberRequest
import com.vertyll.veds.projectmanagement.project.infrastructure.web.security.CurrentUser
import com.vertyll.veds.shared.web.security.AuthorizedInUseCase
import com.vertyll.veds.shared.web.security.ScopedToCaller
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@Tag(name = "Project invitations", description = "Invite users to a project and respond to invitations")
internal class ProjectInvitationController(
    private val invitationServiceCommands: ProjectInvitationCommandUseCase,
    private val invitationServiceQueries: ProjectInvitationQueryUseCase,
) {
    @PostMapping("/projects/{projectId}/invitations")
    @AuthorizedInUseCase("ProjectInvitationCommandService — the invitation and the project decide together")
    @Operation(summary = "Invite a user to a project")
    @ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived, or the person has an invitation already.")
    fun invite(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody
        request: InviteMemberRequest,
    ): ResponseEntity<ProjectInvitationResponse> {
        val invitation = invitationServiceCommands.invite(projectId, request.toCommand(), CurrentUser.idOf(jwt))
        return ResponseEntity.status(HttpStatus.CREATED).body(invitation)
    }

    @GetMapping("/project-invitations")
    @ScopedToCaller("the invitee e-mail comes from the token, so only the caller's own invitations are found")
    @Operation(summary = "List the current user's pending invitations")
    fun getMyInvitations(
        @AuthenticationPrincipal jwt: Jwt,
    ): ResponseEntity<ListResponse<ProjectInvitationResponse>> {
        val invitations = invitationServiceQueries.getMyInvitations(CurrentUser.emailOf(jwt))
        return ResponseEntity.ok(ListResponse(invitations))
    }

    @PutMapping("/project-invitations/{invitationId}/acceptance")
    @AuthorizedInUseCase("ProjectInvitationCommandService — the invitation names its invitee")
    @Operation(summary = "Accept an invitation")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The invitation is answered, or the caller is a member already.")
    @ApiResponse(responseCode = "410", description = "The invitation has expired.")
    fun accept(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable invitationId: UUID,
    ): ResponseEntity<ProjectInvitationResponse> {
        val invitation =
            invitationServiceCommands.acceptInvitation(
                invitationId = invitationId,
                actor = CurrentUser.identityOf(jwt).toActor(),
            )
        return ResponseEntity.ok(invitation)
    }

    @PutMapping("/project-invitations/{invitationId}/rejection")
    @AuthorizedInUseCase("ProjectInvitationCommandService — the invitation names its invitee")
    @Operation(summary = "Reject an invitation")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The invitation is answered already.")
    @ApiResponse(responseCode = "410", description = "The invitation has expired.")
    fun reject(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable invitationId: UUID,
    ): ResponseEntity<ProjectInvitationResponse> {
        val invitation =
            invitationServiceCommands.rejectInvitation(
                invitationId = invitationId,
                actor = CurrentUser.identityOf(jwt).toActor(),
            )
        return ResponseEntity.ok(invitation)
    }
}
