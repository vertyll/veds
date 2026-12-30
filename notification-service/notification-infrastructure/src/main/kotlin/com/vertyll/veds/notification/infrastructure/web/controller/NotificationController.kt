package com.vertyll.veds.notification.infrastructure.web.controller

import com.vertyll.veds.notification.application.command.DismissNotificationsCommand
import com.vertyll.veds.notification.application.command.MarkReadCommand
import com.vertyll.veds.notification.application.dto.NotificationResponse
import com.vertyll.veds.notification.application.dto.NotificationSearchParams
import com.vertyll.veds.notification.application.dto.NotificationSettingsResponse
import com.vertyll.veds.notification.application.dto.UnreadCountResponse
import com.vertyll.veds.notification.application.port.inbound.command.NotificationCommandUseCase
import com.vertyll.veds.notification.application.port.inbound.query.NotificationQueryUseCase
import com.vertyll.veds.notification.domain.model.NotificationType
import com.vertyll.veds.notification.infrastructure.web.dto.ChooseNotificationsRequest
import com.vertyll.veds.notification.infrastructure.web.dto.UpdateSettingsRequest
import com.vertyll.veds.notification.infrastructure.web.security.CurrentUser
import com.vertyll.veds.shared.web.http.ETagUtils
import com.vertyll.veds.shared.web.paging.PageQuery
import com.vertyll.veds.shared.web.paging.PagedResponse
import com.vertyll.veds.shared.web.paging.TotalCount
import com.vertyll.veds.shared.web.security.ScopedToCaller
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/notifications")
@Tag(name = "Notifications", description = "Notification inbox and delivery settings")
@ScopedToCaller("CurrentUser.idOf narrows every read and write to the recipient in the token")
internal class NotificationController(
    private val commands: NotificationCommandUseCase,
    private val queries: NotificationQueryUseCase,
) {
    // Each request parameter is bound and documented on its own, as the endpoint's contract.
    @GetMapping
    @Operation(summary = "List the caller's notifications")
    @Suppress("LongParameterList")
    fun list(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam("only_unread", defaultValue = "false") onlyUnread: Boolean,
        @RequestParam("project_id", required = false) projectId: UUID?,
        @RequestParam(required = false) type: NotificationType?,
        @Valid @ParameterObject page: PageQuery,
        @RequestHeader(TotalCount.PREFER, required = false) prefer: String?,
    ): ResponseEntity<PagedResponse<NotificationResponse>> {
        val notifications =
            queries.list(
                params = NotificationSearchParams(onlyUnread, projectId, type),
                actorId = CurrentUser.idOf(jwt),
                pageRequest = page.toPageRequest(prefer),
            )
        return ResponseEntity.ok(PagedResponse.of(notifications))
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Count the caller's unread notifications")
    fun unreadCount(
        @AuthenticationPrincipal jwt: Jwt,
    ): ResponseEntity<UnreadCountResponse> {
        val unread = queries.unreadCount(CurrentUser.idOf(jwt))
        return ResponseEntity.ok(UnreadCountResponse(unread))
    }

    @PostMapping("/readings")
    @Operation(summary = "Mark notifications as read, those named or all of them")
    @ApiResponse(responseCode = "204", description = "No Content")
    fun markRead(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody
        request: ChooseNotificationsRequest,
    ): ResponseEntity<Any> {
        val actorId = CurrentUser.idOf(jwt)
        if (request.all) commands.markAllRead(actorId) else commands.markRead(MarkReadCommand(request.notificationIds), actorId)
        return ResponseEntity.noContent().build()
    }

    @PostMapping("/dismissals")
    @Operation(summary = "Take notifications off the list, those named or all of them")
    @ApiResponse(responseCode = "204", description = "No Content")
    fun dismiss(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody
        request: ChooseNotificationsRequest,
    ): ResponseEntity<Any> {
        val actorId = CurrentUser.idOf(jwt)
        if (request.all) commands.dismissAll(actorId) else commands.dismiss(DismissNotificationsCommand(request.notificationIds), actorId)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/settings")
    @Operation(summary = "Get the caller's delivery settings")
    fun getSettings(
        @AuthenticationPrincipal jwt: Jwt,
    ): ResponseEntity<NotificationSettingsResponse> {
        val settings = queries.getSettings(CurrentUser.idOf(jwt))
        return ResponseEntity.ok(settings)
    }

    @PutMapping("/settings")
    @Operation(summary = "Update the caller's delivery settings")
    fun updateSettings(
        @AuthenticationPrincipal jwt: Jwt,
        @Valid @RequestBody
        request: UpdateSettingsRequest,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<NotificationSettingsResponse> {
        val settings =
            commands.updateSettings(
                command = request.toCommand(),
                actorId = CurrentUser.idOf(jwt),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return ResponseEntity.ok(settings)
    }
}
