package com.vertyll.veds.projectmanagement.task.infrastructure.project

import com.vertyll.veds.projectmanagement.task.domain.model.UserRef
import com.vertyll.veds.projectmanagement.task.domain.repository.UserDirectoryRepository
import org.springframework.stereotype.Component
import java.util.UUID
import com.vertyll.veds.projectmanagement.project.domain.model.UserRef as ProjectUserRef
import com.vertyll.veds.projectmanagement.project.domain.repository.UserDirectoryRepository as ProjectUserDirectory

/** Reads and records users in the service's one copy of iam's users, which the project module keeps. */
@Component
internal class UserDirectoryAdapter(
    private val users: ProjectUserDirectory,
) : UserDirectoryRepository {
    override fun save(user: UserRef): UserRef =
        users
            .save(
                ProjectUserRef(
                    userId = user.userId,
                    email = user.email,
                    firstName = user.firstName,
                    lastName = user.lastName,
                    avatarFileId = user.avatarFileId,
                ),
            ).toTaskRef()

    override fun findById(userId: UUID): UserRef? = users.findById(userId)?.toTaskRef()

    override fun findAllByIds(userIds: Collection<UUID>): List<UserRef> = users.findAllByIds(userIds).map { it.toTaskRef() }

    private fun ProjectUserRef.toTaskRef() =
        UserRef(
            userId = userId,
            email = email,
            firstName = firstName,
            lastName = lastName,
            avatarFileId = avatarFileId,
        )
}
