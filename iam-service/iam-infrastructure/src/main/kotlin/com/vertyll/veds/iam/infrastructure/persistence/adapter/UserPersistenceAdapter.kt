package com.vertyll.veds.iam.infrastructure.persistence.adapter

import com.vertyll.veds.iam.domain.model.User
import com.vertyll.veds.iam.domain.repository.UserRepository
import com.vertyll.veds.iam.infrastructure.persistence.entity.RoleJpaEntity
import com.vertyll.veds.iam.infrastructure.persistence.entity.UserJpaEntity
import com.vertyll.veds.iam.infrastructure.persistence.repository.RoleJpaRepository
import com.vertyll.veds.iam.infrastructure.persistence.repository.UserJpaRepository
import com.vertyll.veds.shared.web.paging.Keyset
import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.sharedpaging.PageResult
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class UserPersistenceAdapter(
    private val repository: UserJpaRepository,
    private val roleJpaRepository: RoleJpaRepository,
) : UserRepository {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    override fun save(user: User): User {
        val managedRoles: MutableSet<RoleJpaEntity> = roleJpaRepository.findByNameIn(user.roles).toMutableSet()
        val missing = user.roles - managedRoles.mapTo(mutableSetOf()) { it.name }
        check(missing.isEmpty()) { "cannot assign roles that do not exist to a user: $missing" }
        val entity =
            UserJpaEntity(
                id = user.id,
                keycloakId = user.keycloakId,
                email = user.email,
                firstName = user.firstName,
                lastName = user.lastName,
                roles = managedRoles,
                avatarFileId = user.avatarFileId,
                phoneNumber = user.phoneNumber,
                address = user.address,
                createdAt = user.createdAt,
                updatedAt = user.updatedAt,
                version = user.version,
            )
        return repository.saveAndFlush(entity).toDomain()
    }

    override fun findById(id: Long): User? = repository.findById(id).orElse(null)?.toDomain()

    override fun findByEmail(email: String): User? = repository.findByEmail(email).orElse(null)?.toDomain()

    override fun findByKeycloakId(keycloakId: UUID): User? = repository.findByKeycloakId(keycloakId).orElse(null)?.toDomain()

    override fun existsByEmail(email: String): Boolean = repository.existsByEmail(email)

    override fun findAll(pageRequest: PageRequest): PageResult<User> = read(pageRequest, term = "")

    override fun search(
        term: String,
        pageRequest: PageRequest,
    ): PageResult<User> = read(pageRequest, term)

    private fun read(
        pageRequest: PageRequest,
        term: String,
    ): PageResult<User> {
        val count = {
            entityManager
                .createQuery("SELECT COUNT(u) FROM UserJpaEntity u WHERE $MATCHES", Long::class.javaObjectType)
                .setParameter(TERM, term)
                .singleResult
        }
        val page =
            PageResult.read(pageRequest, count, { id: Long -> mapOf(ID to id) }) { place, limit ->
                val query =
                    entityManager
                        .createQuery(
                            """
                            SELECT u.id FROM UserJpaEntity u
                            WHERE $MATCHES AND ${BY_ID.isBeyond(place)}
                            ORDER BY ${BY_ID.orderFrom(place)}
                            """.trimIndent(),
                            Long::class.javaObjectType,
                        ).setParameter(TERM, term)
                BY_ID.read(query, place, limit)
            }
        // Read apart from the page, which a join with the roles would cut short.
        val users = repository.findAllByIdIn(page.content).associateBy { it.id }
        return page.map { users.getValue(it).toDomain() }
    }

    override fun countByRole(roleName: String): Long = repository.countByRoleName(roleName)

    override fun deleteById(id: Long) {
        repository.deleteById(id)
    }

    private companion object {
        const val ID = "id"
        const val TERM = "term"
        const val MATCHES =
            """
            (LOWER(u.email) LIKE LOWER(CONCAT('%', :term, '%'))
            OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :term, '%'))
            OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :term, '%')))
            """
        val BY_ID = Keyset(Keyset.Field(name = ID, expression = "u.id"))
    }
}

private fun UserJpaEntity.toDomain(): User =
    User(
        id = this.id,
        keycloakId = this.keycloakId,
        email = this.email,
        firstName = this.firstName,
        lastName = this.lastName,
        roles = this.roles.mapTo(mutableSetOf()) { it.name },
        avatarFileId = this.avatarFileId,
        phoneNumber = this.phoneNumber,
        address = this.address,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        version = this.version,
    )
