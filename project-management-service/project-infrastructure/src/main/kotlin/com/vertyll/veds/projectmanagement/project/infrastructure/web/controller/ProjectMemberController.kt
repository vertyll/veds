package com.vertyll.veds.projectmanagement.project.infrastructure.web.controller

import com.vertyll.veds.projectmanagement.project.application.dto.ListResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectMemberResponse
import com.vertyll.veds.projectmanagement.project.application.port.inbound.command.ProjectMembershipCommandUseCase
import com.vertyll.veds.projectmanagement.project.application.port.inbound.query.ProjectMembershipQueryUseCase
import com.vertyll.veds.projectmanagement.project.infrastructure.web.dto.UpdateMemberRoleRequest
import com.vertyll.veds.projectmanagement.project.infrastructure.web.security.CurrentUser
import com.vertyll.veds.shared.web.http.ETagUtils
import com.vertyll.veds.shared.web.security.AuthorizedInUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.Locale
import java.util.UUID

@RestController
@RequestMapping("/projects/{projectId}/users")
@Tag(name = "Project members", description = "Membership management within a project")
@AuthorizedInUseCase("ProjectAuthorizationService — membership decides who may change membership")
internal class ProjectMemberController(
    private val membershipServiceCommands: ProjectMembershipCommandUseCase,
    private val membershipServiceQueries: ProjectMembershipQueryUseCase,
) {
    @GetMapping
    @Operation(summary = "List members of a project")
    fun getMembers(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        locale: Locale,
    ): ResponseEntity<ListResponse<ProjectMemberResponse>> {
        val members =
            membershipServiceQueries.getMembers(
                projectId = projectId,
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
            )
        return ResponseEntity.ok(ListResponse(members))
    }

    @GetMapping("/me/permissions")
    @Operation(summary = "Get the current user's effective permissions in a project")
    fun getMyPermissions(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
    ): ResponseEntity<ListResponse<String>> {
        val permissions = membershipServiceQueries.getEffectivePermissions(projectId, CurrentUser.idOf(jwt))
        return ResponseEntity.ok(ListResponse(permissions.toList()))
    }

    // Each request parameter is bound and documented on its own, as the endpoint's contract.
    @PutMapping("/{memberId}")
    @Operation(summary = "Change a member's project role")
    @Suppress("LongParameterList")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived, or the member owns it.")
    fun updateMemberRole(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable memberId: UUID,
        @Valid @RequestBody
        request: UpdateMemberRoleRequest,
        locale: Locale,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<ProjectMemberResponse> {
        val member =
            membershipServiceCommands.updateMemberRole(
                projectId = projectId,
                memberId = memberId,
                command = request.toCommand(),
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return ResponseEntity.ok(member)
    }

    @DeleteMapping("/{memberId}")
    @Operation(summary = "Remove a member from a project")
    @ApiResponse(responseCode = "204", description = "No Content")
    @ApiResponse(responseCode = "409", description = "The project is archived, or the member owns it.")
    fun removeMember(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @PathVariable memberId: UUID,
    ): ResponseEntity<Any> {
        membershipServiceCommands.removeMember(projectId, memberId, CurrentUser.idOf(jwt))
        return ResponseEntity.noContent().build()
    }
}
