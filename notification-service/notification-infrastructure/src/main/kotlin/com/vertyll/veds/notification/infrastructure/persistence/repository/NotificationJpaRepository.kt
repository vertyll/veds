package com.vertyll.veds.notification.infrastructure.persistence.repository

import com.vertyll.veds.notification.infrastructure.persistence.entity.NotificationJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
internal interface NotificationJpaRepository : JpaRepository<NotificationJpaEntity, UUID> {
    fun countByRecipientIdAndIsReadFalseAndIsActiveTrue(recipientId: UUID): Long

    fun findAllByRecipientIdAndIsReadFalseAndIsActiveTrue(recipientId: UUID): List<NotificationJpaEntity>

    fun findAllByRecipientIdAndIsActiveTrue(recipientId: UUID): List<NotificationJpaEntity>

    fun findAllBySubjectId(subjectId: UUID): List<NotificationJpaEntity>
}
