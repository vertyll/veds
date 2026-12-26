package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.repository

import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.entity.UserRefJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Repository
internal interface UserRefJpaRepository : JpaRepository<UserRefJpaEntity, UUID> {
    /**
     * One conditional write, so an event that arrives late cannot overwrite a newer state. A user
     * without a version comes from a token, and replaces only another such one.
     */
    @Transactional
    @Modifying
    @Query(
        nativeQuery = true,
        value = """
            INSERT INTO user_ref (user_id, email, first_name, last_name, avatar_file_id, version, updated_at)
            VALUES (
                :userId, :email, CAST(:firstName AS VARCHAR), CAST(:lastName AS VARCHAR),
                CAST(:avatarFileId AS UUID), CAST(:version AS BIGINT), :updatedAt
            )
            ON CONFLICT (user_id) DO UPDATE
            SET email = EXCLUDED.email,
                first_name = EXCLUDED.first_name,
                last_name = EXCLUDED.last_name,
                avatar_file_id = EXCLUDED.avatar_file_id,
                version = EXCLUDED.version,
                updated_at = EXCLUDED.updated_at
            WHERE user_ref.version IS NULL OR user_ref.version <= EXCLUDED.version
        """,
    )
    fun saveUnlessNewerIsKnown(
        userId: UUID,
        email: String,
        firstName: String?,
        lastName: String?,
        avatarFileId: UUID?,
        version: Long?,
        updatedAt: Instant,
    )
}
