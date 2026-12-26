package com.vertyll.veds.projectmanagement.project.domain.repository

import com.vertyll.veds.projectmanagement.project.domain.model.UserRef
import java.util.UUID

interface UserDirectoryRepository {
    /**
     * Keeps [user] unless a newer version is already known. What a token says of a user has no
     * version, so it never replaces what iam-service has announced.
     */
    fun save(user: UserRef)

    fun findById(userId: UUID): UserRef?

    fun findAllByIds(userIds: Collection<UUID>): List<UserRef>
}
