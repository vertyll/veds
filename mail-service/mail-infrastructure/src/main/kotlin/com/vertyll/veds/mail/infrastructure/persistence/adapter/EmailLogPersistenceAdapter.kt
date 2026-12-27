package com.vertyll.veds.mail.infrastructure.persistence.adapter

import com.vertyll.veds.mail.domain.model.EmailLog
import com.vertyll.veds.mail.domain.model.EmailStatus
import com.vertyll.veds.mail.domain.repository.EmailLogRepository
import com.vertyll.veds.mail.infrastructure.persistence.entity.EmailLogJpaEntity
import com.vertyll.veds.mail.infrastructure.persistence.repository.EmailLogJpaRepository
import com.vertyll.veds.shared.web.paging.Keyset
import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.sharedpaging.PageResult
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.time.Instant

@Component
internal class EmailLogPersistenceAdapter(
    private val repository: EmailLogJpaRepository,
) : EmailLogRepository {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    override fun save(emailLog: EmailLog): EmailLog = repository.save(emailLog.toJpaEntity()).toDomain()

    override fun findById(id: Long): EmailLog? = repository.findByIdOrNull(id)?.toDomain()

    override fun findAll(pageRequest: PageRequest): PageResult<EmailLog> =
        PageResult
            .read(pageRequest, repository.count(), EmailLogJpaEntity::keys) { place, limit ->
                val query =
                    entityManager.createQuery(
                        """
                        SELECT e FROM EmailLogJpaEntity e
                        WHERE ${NEWEST_FIRST.isBeyond(place)}
                        ORDER BY ${NEWEST_FIRST.orderFrom(place)}
                        """.trimIndent(),
                        EmailLogJpaEntity::class.java,
                    )
                NEWEST_FIRST.read(query, place, limit)
            }.map { it.toDomain() }

    override fun findByRecipient(recipient: String): List<EmailLog> = repository.findByRecipient(recipient).map { it.toDomain() }

    override fun findByTemplateName(templateName: String): List<EmailLog> =
        repository.findByTemplateName(templateName).map { it.toDomain() }

    override fun findBySentAtBetween(
        start: Instant,
        end: Instant,
    ): List<EmailLog> =
        repository.findBySentAtBetween(start, end).map {
            it.toDomain()
        }

    override fun countByStatusAndSentAtBetween(
        status: EmailStatus,
        start: Instant,
        end: Instant,
    ): Long = repository.countByStatusAndSentAtBetween(status, start, end)

    override fun findRecentFailedEmails(limit: Int): List<EmailLog> = repository.findRecentFailedEmails().take(limit).map { it.toDomain() }

    private companion object {
        val NEWEST_FIRST =
            Keyset(
                Keyset.Field(name = CREATED_AT, expression = "e.createdAt", descending = true),
                Keyset.Field(name = ID, expression = "e.id", descending = true),
            )
    }
}

private const val CREATED_AT = "createdAt"
private const val ID = "id"

private fun EmailLogJpaEntity.keys(): Map<String, Any> = mapOf(CREATED_AT to createdAt, ID to requireNotNull(id))

private fun EmailLog.toJpaEntity() =
    EmailLogJpaEntity(
        id = this.id,
        recipient = this.recipient,
        subject = this.subject,
        templateName = this.templateName,
        variables = this.variables,
        replyTo = this.replyTo,
        status = this.status,
        errorMessage = this.errorMessage,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        sentAt = this.sentAt,
    )

private fun EmailLogJpaEntity.toDomain() =
    EmailLog(
        id = this.id,
        recipient = this.recipient,
        subject = this.subject,
        templateName = this.templateName,
        variables = this.variables,
        replyTo = this.replyTo,
        status = this.status,
        errorMessage = this.errorMessage,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        sentAt = this.sentAt,
    )
