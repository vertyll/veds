package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.adapter

import com.vertyll.veds.projectmanagement.project.domain.model.UserRef
import com.vertyll.veds.projectmanagement.project.domain.repository.UserDirectoryRepository
import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.entity.UserRefJpaEntity
import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.repository.UserRefJpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class UserDirectoryPersistenceAdapter(
    private val repository: UserRefJpaRepository,
) : UserDirectoryRepository {
    override fun save(user: UserRef) =
        repository.saveUnlessNewerIsKnown(
            userId = user.userId,
            email = user.email,
            firstName = user.firstName,
            lastName = user.lastName,
            avatarFileId = user.avatarFileId,
            version = user.version,
            updatedAt = user.updatedAt,
        )

    override fun findById(userId: UUID): UserRef? = repository.findByIdOrNull(userId)?.toDomain()

    override fun findAllByIds(userIds: Collection<UUID>): List<UserRef> =
        if (userIds.isEmpty()) emptyList() else repository.findAllById(userIds).map { it.toDomain() }
}

internal fun UserRefJpaEntity.toDomain() =
    UserRef(
        userId = this.userId,
        email = this.email,
        firstName = this.firstName,
        lastName = this.lastName,
        avatarFileId = this.avatarFileId,
        version = this.version,
        updatedAt = this.updatedAt,
    )
