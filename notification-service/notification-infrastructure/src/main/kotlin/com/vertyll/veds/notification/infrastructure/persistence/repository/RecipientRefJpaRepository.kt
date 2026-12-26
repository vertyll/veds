package com.vertyll.veds.notification.infrastructure.persistence.repository

import com.vertyll.veds.notification.infrastructure.persistence.entity.RecipientRefJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.Optional
import java.util.UUID

@Repository
internal interface RecipientRefJpaRepository : JpaRepository<RecipientRefJpaEntity, UUID> {
    /** One conditional write, so an event that arrives late cannot overwrite a newer state. */
    @Transactional
    @Modifying
    @Query(
        nativeQuery = true,
        value = """
            INSERT INTO recipient_ref (user_id, email, display_name, version, updated_at)
            VALUES (:userId, :email, CAST(:displayName AS VARCHAR), :version, :updatedAt)
            ON CONFLICT (user_id) DO UPDATE
            SET email = EXCLUDED.email,
                display_name = EXCLUDED.display_name,
                version = EXCLUDED.version,
                updated_at = EXCLUDED.updated_at
            WHERE recipient_ref.version <= EXCLUDED.version
        """,
    )
    fun saveUnlessNewerIsKnown(
        userId: UUID,
        email: String,
        displayName: String?,
        version: Long,
        updatedAt: Instant,
    )

    fun findByEmailIgnoreCase(email: String): Optional<RecipientRefJpaEntity>
}
