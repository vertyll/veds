package com.vertyll.veds.projectmanagement.task.application

import com.vertyll.veds.projectmanagement.task.domain.model.UserRef
import com.vertyll.veds.projectmanagement.task.domain.repository.UserDirectoryRepository
import java.util.UUID

internal class InMemoryUserDirectory : UserDirectoryRepository {
    val stored = linkedMapOf<UUID, UserRef>()

    override fun save(user: UserRef) = user.also { stored[it.userId] = it }

    override fun findById(userId: UUID) = stored[userId]

    override fun findAllByIds(userIds: Collection<UUID>) = userIds.mapNotNull { stored[it] }
}
