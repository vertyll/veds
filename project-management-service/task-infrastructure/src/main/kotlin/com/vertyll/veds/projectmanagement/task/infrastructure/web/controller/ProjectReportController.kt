package com.vertyll.veds.projectmanagement.task.infrastructure.web.controller

import com.vertyll.veds.projectmanagement.task.application.dto.ProjectSummaryResponse
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectTimeFilter
import com.vertyll.veds.projectmanagement.task.application.port.inbound.query.ProjectReportQueryUseCase
import com.vertyll.veds.projectmanagement.task.infrastructure.web.dto.ProjectWorkLogResponse
import com.vertyll.veds.projectmanagement.task.infrastructure.web.security.CurrentUser
import com.vertyll.veds.shared.web.paging.PageQuery
import com.vertyll.veds.shared.web.paging.TotalCount
import com.vertyll.veds.shared.web.security.AuthorizedInUseCase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

@RestController
@RequestMapping("/projects/{projectId}")
@Tag(name = "Project reports", description = "How a project stands and where its time went")
@AuthorizedInUseCase("TaskAuthorizationService — a report counts only the tasks the caller may see")
internal class ProjectReportController(
    private val reportQueries: ProjectReportQueryUseCase,
) {
    @GetMapping("/summary")
    @Operation(summary = "Summarize a project's tasks, epics and pace")
    fun getSummary(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        locale: Locale,
    ): ResponseEntity<ProjectSummaryResponse> =
        ResponseEntity.ok(reportQueries.getSummary(projectId, CurrentUser.idOf(jwt), CurrentUser.languageOf(locale)))

    // Each request parameter is bound and documented on its own, as the endpoint's contract.
    @GetMapping("/work-log-entries")
    @Operation(summary = "List the work logged in a project over a period")
    @Suppress("LongParameterList")
    fun getWorkLog(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable projectId: UUID,
        @RequestParam from: LocalDate,
        @RequestParam to: LocalDate,
        @RequestParam("author_id", required = false) authorId: UUID?,
        @Valid @ParameterObject page: PageQuery,
        @RequestHeader(TotalCount.PREFER, required = false) prefer: String?,
    ): ResponseEntity<ProjectWorkLogResponse> {
        val workLog =
            reportQueries.getWorkLog(
                projectId = projectId,
                actorId = CurrentUser.idOf(jwt),
                filter = ProjectTimeFilter(from = from, to = to, authorId = authorId),
                pageRequest = page.toPageRequest(prefer),
            )
        return ResponseEntity.ok(ProjectWorkLogResponse.from(workLog))
    }
}
