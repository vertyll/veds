package com.vertyll.veds.iam.application

import com.vertyll.veds.iam.domain.model.PageRequest
import com.vertyll.veds.iam.domain.model.PageResult
import com.vertyll.veds.iam.domain.model.User
import com.vertyll.veds.iam.domain.repository.UserRepository
import java.util.UUID

internal class InMemoryUserRepository : UserRepository {
    val stored = linkedMapOf<Long, User>()
    private var nextId = 1L

    fun given(vararg users: User) = users.forEach { stored[it.id!!] = it }

    override fun save(user: User): User {
        val withId = user.id?.let { user } ?: user.copy(id = nextId++)
        stored[withId.id!!] = withId
        return withId
    }

    override fun findById(id: Long) = stored[id]

    override fun findByEmail(email: String) = stored.values.firstOrNull { it.email == email }

    override fun findByKeycloakId(keycloakId: UUID) = stored.values.firstOrNull { it.keycloakId == keycloakId }

    override fun existsByEmail(email: String) = findByEmail(email) != null

    override fun findAll(pageRequest: PageRequest) =
        PageResult(content = stored.values.toList(), offset = 0, limit = stored.size, totalElements = stored.size.toLong())

    override fun search(
        term: String,
        pageRequest: PageRequest,
    ): PageResult<User> {
        val matching =
            stored.values.filter { user ->
                user.email.contains(term, ignoreCase = true) ||
                    user.firstName.contains(term, ignoreCase = true) ||
                    user.lastName.contains(term, ignoreCase = true)
            }
        return PageResult(content = matching, offset = 0, limit = matching.size, totalElements = matching.size.toLong())
    }

    override fun countByRole(roleName: String) = stored.values.count { user -> roleName in user.roles }.toLong()

    override fun deleteById(id: Long) {
        stored.remove(id)
    }
}
