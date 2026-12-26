package com.vertyll.veds.notification.application.service.query

import com.vertyll.veds.notification.application.dto.NotificationResponse
import com.vertyll.veds.notification.application.dto.NotificationSearchParams
import com.vertyll.veds.notification.application.dto.NotificationSettingsResponse
import com.vertyll.veds.notification.application.dto.PagedResponse
import com.vertyll.veds.notification.application.dto.PaginationMeta
import com.vertyll.veds.notification.application.port.inbound.query.NotificationQueryUseCase
import com.vertyll.veds.notification.domain.model.NotificationSearchCriteria
import com.vertyll.veds.notification.domain.model.PageRequest
import com.vertyll.veds.notification.domain.repository.NotificationRepository
import com.vertyll.veds.notification.domain.repository.NotificationSettingsRepository
import java.util.UUID

class NotificationQueryService(
    private val notificationRepository: NotificationRepository,
    private val settingsRepository: NotificationSettingsRepository,
) : NotificationQueryUseCase {
    override fun list(
        params: NotificationSearchParams,
        actorId: UUID,
        pageRequest: PageRequest,
    ): PagedResponse<NotificationResponse> {
        val criteria =
            NotificationSearchCriteria(
                recipientId = actorId,
                onlyUnread = params.onlyUnread,
                projectId = params.projectId,
                type = params.type,
            )
        val result = notificationRepository.search(criteria, pageRequest)

        return PagedResponse(
            items = result.content.map(NotificationResponse::from),
            pagination =
                PaginationMeta(
                    total = result.totalElements,
                    offset = result.offset,
                    limit = result.limit,
                ),
        )
    }

    override fun unreadCount(actorId: UUID): Long = notificationRepository.countUnread(actorId)

    override fun getSettings(actorId: UUID): NotificationSettingsResponse =
        NotificationSettingsResponse.from(settingsRepository.findByUserId(actorId))
}
