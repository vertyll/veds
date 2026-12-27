package com.vertyll.veds.notification.application.service.query

import com.vertyll.veds.notification.application.dto.NotificationResponse
import com.vertyll.veds.notification.application.dto.NotificationSearchParams
import com.vertyll.veds.notification.application.dto.NotificationSettingsResponse
import com.vertyll.veds.notification.application.port.inbound.query.NotificationQueryUseCase
import com.vertyll.veds.notification.domain.model.NotificationSearchCriteria
import com.vertyll.veds.notification.domain.repository.NotificationRepository
import com.vertyll.veds.notification.domain.repository.NotificationSettingsRepository
import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.sharedpaging.PageResult
import java.util.UUID

class NotificationQueryService(
    private val notificationRepository: NotificationRepository,
    private val settingsRepository: NotificationSettingsRepository,
) : NotificationQueryUseCase {
    override fun list(
        params: NotificationSearchParams,
        actorId: UUID,
        pageRequest: PageRequest,
    ): PageResult<NotificationResponse> {
        val criteria =
            NotificationSearchCriteria(
                recipientId = actorId,
                onlyUnread = params.onlyUnread,
                projectId = params.projectId,
                type = params.type,
            )
        return notificationRepository.search(criteria, pageRequest).map(NotificationResponse::from)
    }

    override fun unreadCount(actorId: UUID): Long = notificationRepository.countUnread(actorId)

    override fun getSettings(actorId: UUID): NotificationSettingsResponse =
        NotificationSettingsResponse.from(settingsRepository.findByUserId(actorId))
}
