package com.vertyll.veds.notification.infrastructure.persistence.adapter

import com.vertyll.veds.notification.domain.model.Notification
import com.vertyll.veds.notification.domain.model.NotificationSearchCriteria
import com.vertyll.veds.notification.domain.repository.NotificationRepository
import com.vertyll.veds.notification.infrastructure.persistence.entity.NotificationJpaEntity
import com.vertyll.veds.notification.infrastructure.persistence.repository.NotificationJpaRepository
import com.vertyll.veds.shared.web.paging.Keyset
import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.sharedpaging.PageResult
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.TypedQuery
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class NotificationPersistenceAdapter(
    private val repository: NotificationJpaRepository,
) : NotificationRepository {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    override fun save(notification: Notification): Notification = repository.save(notification.toEntity()).toDomain()

    override fun saveAll(notifications: Collection<Notification>): List<Notification> =
        repository.saveAll(notifications.map { it.toEntity() }).map { it.toDomain() }

    override fun findById(id: UUID): Notification? = repository.findByIdOrNull(id)?.toDomain()

    override fun search(
        criteria: NotificationSearchCriteria,
        pageRequest: PageRequest,
    ): PageResult<Notification> {
        val count = {
            entityManager
                .createQuery("SELECT COUNT(n) FROM NotificationJpaEntity n WHERE $MATCHES", Long::class.javaObjectType)
                .applyCriteria(criteria)
                .singleResult
        }

        return PageResult
            .read(pageRequest, count, NotificationJpaEntity::keys) { place, limit ->
                val query =
                    entityManager
                        .createQuery(
                            """
                            SELECT n FROM NotificationJpaEntity n
                            WHERE $MATCHES AND ${NEWEST_FIRST.isBeyond(place)}
                            ORDER BY ${NEWEST_FIRST.orderFrom(place)}
                            """.trimIndent(),
                            NotificationJpaEntity::class.java,
                        ).applyCriteria(criteria)
                NEWEST_FIRST.read(query, place, limit)
            }.map { it.toDomain() }
    }

    override fun countUnread(recipientId: UUID): Long = repository.countByRecipientIdAndIsReadFalseAndIsActiveTrue(recipientId)

    override fun findAllUnreadBy(recipientId: UUID): List<Notification> =
        repository.findAllByRecipientIdAndIsReadFalseAndIsActiveTrue(recipientId).map { it.toDomain() }

    override fun findAllActiveBy(recipientId: UUID): List<Notification> =
        repository.findAllByRecipientIdAndIsActiveTrue(recipientId).map { it.toDomain() }

    override fun findAllBySubjectId(subjectId: UUID): List<Notification> = repository.findAllBySubjectId(subjectId).map { it.toDomain() }

    private fun <T> TypedQuery<T>.applyCriteria(criteria: NotificationSearchCriteria): TypedQuery<T> =
        setParameter("recipientId", criteria.recipientId)
            .setParameter("onlyUnread", criteria.onlyUnread)
            .setParameter("projectId", criteria.projectId)
            .setParameter("type", criteria.type)

    private companion object {
        const val MATCHES =
            """
            n.recipientId = :recipientId
            AND n.isActive = TRUE
            AND (:onlyUnread = FALSE OR n.isRead = FALSE)
            AND (:projectId IS NULL OR n.projectId = :projectId)
            AND (:type IS NULL OR n.type = :type)
            """
        val NEWEST_FIRST =
            Keyset(
                Keyset.Field(name = CREATED_AT, expression = "n.createdAt", descending = true),
                Keyset.Field(name = ID, expression = "n.id"),
            )
    }
}

private const val CREATED_AT = "createdAt"
private const val ID = "id"

private fun NotificationJpaEntity.keys(): Map<String, Any> = mapOf(CREATED_AT to createdAt, ID to id)

private fun Notification.toEntity() =
    NotificationJpaEntity(
        id = id,
        recipientId = recipientId,
        type = type,
        params = params.toMutableMap(),
        projectId = projectId,
        subjectId = subjectId,
        isRead = isRead,
        readAt = readAt,
        isActive = isActive,
        createdAt = createdAt,
        version = version,
    )

internal fun NotificationJpaEntity.toDomain() =
    Notification(
        id = id,
        recipientId = recipientId,
        type = type,
        params = params.toMap(),
        projectId = projectId,
        subjectId = subjectId,
        isRead = isRead,
        readAt = readAt,
        isActive = isActive,
        createdAt = createdAt,
        version = version,
    )
