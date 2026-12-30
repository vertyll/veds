package com.vertyll.veds.projectmanagement.project.infrastructure.web.controller

import com.vertyll.veds.projectmanagement.project.application.dto.ProjectDetailsResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectFormResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectListItemResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectSearchParams
import com.vertyll.veds.projectmanagement.project.application.port.inbound.command.ProjectCommandUseCase
import com.vertyll.veds.projectmanagement.project.application.port.inbound.query.ProjectQueryUseCase
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortField
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortOrder
import com.vertyll.veds.projectmanagement.project.infrastructure.web.dto.CreateProjectRequest
import com.vertyll.veds.projectmanagement.project.infrastructure.web.dto.UpdateProjectRequest
import com.vertyll.veds.projectmanagement.project.infrastructure.web.security.CurrentUser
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
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.Locale
import java.util.UUID

@RestController
@RequestMapping("/projects")
@Tag(name = "Projects", description = "Project management APIs")
@AuthorizedInUseCase("ProjectAuthorizationService — the decision needs membership and the project's own state")
internal class ProjectController(
    private val projectServiceCommands: ProjectCommandUseCase,
    private val projectServiceQueries: ProjectQueryUseCase,
    private val address: PublicAddress,
) {
    // Each request parameter is bound and documented on its own, as the endpoint's contract.
    @GetMapping
    @Operation(summary = "List the projects the current user owns or is a member of")
    @Suppress("LongParameterList")
    fun getProjects(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(required = false) q: String?,
        @RequestParam("type_id", required = false) typeId: UUID?,
        @RequestParam("only_active", defaultValue = "true") onlyActive: Boolean,
        @RequestParam("owned_only", defaultValue = "false") ownedOnly: Boolean,
        @Parameter(description = "The fields to sort by, such as `-updated_at,name`") @RequestParam(required = false) sort: String?,
        @Valid @ParameterObject page: PageQuery,
        @RequestHeader(TotalCount.PREFER, required = false) prefer: String?,
    ): ResponseEntity<PagedResponse<ProjectListItemResponse>> {
        val actorId = CurrentUser.idOf(jwt)
        val params =
            ProjectSearchParams(
                searchTerm = q,
                typeId = typeId,
                onlyActive = onlyActive,
                ownedOnly = ownedOnly,
                sort = SortQuery.parse<ProjectSortField>(sort).map { ProjectSortOrder(it.field, it.descending) },
                page = page.toPageRequest(prefer),
            )
        val projects = projectServiceQueries.searchProjects(params, actorId)
        return ResponseEntity.ok(PagedResponse.of(projects))
    }

    @PostMapping
    @Operation(summary = "Create a new project")
    @ApiResponse(
        responseCode = "201",
        description = "Created",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.LOCATION, ref = "#/components/headers/Location")],
    )
    fun createProject(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody
        request: CreateProjectRequest,
    ): ResponseEntity<ProjectResponse> {
        val project = projectServiceCommands.createProject(request.toCommand(), CurrentUser.identityOf(jwt).toActor())
        return ResponseEntity.created(address.of("projects", project.id)).body(project)
    }

    @GetMapping("/{projectId}")
    @Operation(summary = "Get a project by id")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")],
    )
    fun getProject(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
    ): ResponseEntity<ProjectResponse> {
        val project = projectServiceQueries.getProject(projectId, CurrentUser.idOf(jwt))
        return withETag(project, project.version)
    }

    @GetMapping("/{projectId}/details")
    @Operation(summary = "Get a project with members, categories, statuses and the caller's permissions")
    fun getProjectDetails(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        locale: Locale,
    ): ResponseEntity<ProjectDetailsResponse> {
        val details =
            projectServiceQueries.getProjectDetails(
                projectId = projectId,
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
            )
        return ResponseEntity.ok(details)
    }

    @GetMapping("/{projectId}/form")
    @Operation(summary = "Get what the settings of a project are filled from, with its labels in every language")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun getProjectForm(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        locale: Locale,
    ): ResponseEntity<ProjectFormResponse> {
        val form =
            projectServiceQueries.getProjectForm(
                projectId = projectId,
                actorId = CurrentUser.idOf(jwt),
                language = CurrentUser.languageOf(locale),
            )
        return ResponseEntity.ok(form)
    }

    @PutMapping("/{projectId}")
    @Operation(summary = "Update a project")
    @ApiResponse(
        responseCode = "200",
        description = "OK",
        useReturnTypeSchema = true,
        headers = [Header(name = HttpHeaders.ETAG, ref = "#/components/headers/ETag")],
    )
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun updateProject(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @Valid @RequestBody
        request: UpdateProjectRequest,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<ProjectResponse> {
        val project =
            projectServiceCommands.updateProject(
                projectId = projectId,
                command = request.toCommand(),
                actorId = CurrentUser.idOf(jwt),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return withETag(project, project.version)
    }

    @DeleteMapping("/{projectId}")
    @Operation(summary = "Archive a project")
    @ApiResponse(responseCode = "204", description = "No Content")
    @ApiResponse(responseCode = "409", description = "The project is archived.")
    fun archiveProject(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<Any> {
        projectServiceCommands.archiveProject(
            projectId = projectId,
            actorId = CurrentUser.idOf(jwt),
            version = ETagUtils.parseIfMatchToVersion(ifMatch),
        )
        return ResponseEntity.noContent().build()
    }

    private fun <T : Any> withETag(
        body: T,
        version: Long?,
    ): ResponseEntity<T> {
        val etag = ETagUtils.buildWeakETag(version) ?: return ResponseEntity.ok(body)
        return ResponseEntity.ok().eTag(etag).body(body)
    }
}
