package com.vertyll.veds.projectmanagement.task.domain.repository

import com.vertyll.veds.projectmanagement.task.domain.model.UserRef
import java.util.UUID

/**
 * The users the task module shows by name: authors, assignees and members, as the service knows them.
 * A user acting on a task is recorded from the token, so their name shows before iam's own event
 * about them arrives.
 */
interface UserDirectoryRepository {
    fun save(user: UserRef): UserRef

    fun findById(userId: UUID): UserRef?

    fun findAllByIds(userIds: Collection<UUID>): List<UserRef>
}
