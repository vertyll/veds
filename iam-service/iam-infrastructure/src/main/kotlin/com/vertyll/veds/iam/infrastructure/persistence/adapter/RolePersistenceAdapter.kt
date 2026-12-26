package com.vertyll.veds.iam.infrastructure.persistence.adapter

import com.vertyll.veds.iam.domain.model.Role
import com.vertyll.veds.iam.domain.model.RoleScope
import com.vertyll.veds.iam.domain.repository.RoleRepository
import com.vertyll.veds.iam.infrastructure.persistence.entity.PermissionJpaEntity
import com.vertyll.veds.iam.infrastructure.persistence.entity.RoleJpaEntity
import com.vertyll.veds.iam.infrastructure.persistence.repository.PermissionJpaRepository
import com.vertyll.veds.iam.infrastructure.persistence.repository.RoleJpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

@Component
internal class RolePersistenceAdapter(
    private val repository: RoleJpaRepository,
    private val permissionRepository: PermissionJpaRepository,
) : RoleRepository {
    override fun save(role: Role): Role {
        val managedPermissions = permissionRepository.findByNameIn(role.permissions).toMutableSet()
        val missing = role.permissions - managedPermissions.mapTo(mutableSetOf()) { it.name }
        check(missing.isEmpty()) { "cannot grant permissions that do not exist to role '${role.name}': $missing" }
        return repository.saveAndFlush(role.toJpaEntity(managedPermissions)).toDomain()
    }

    override fun findById(id: Long): Role? = repository.findByIdOrNull(id)?.toDomain()

    override fun findByName(name: String): Role? = repository.findByName(name).orElse(null)?.toDomain()

    override fun existsByName(name: String): Boolean = repository.existsByName(name)

    override fun findAll(): List<Role> = repository.findAll().map { it.toDomain() }

    override fun findAllByNames(names: Collection<String>): List<Role> = repository.findByNameIn(names).map { it.toDomain() }

    override fun delete(role: Role) {
        repository.deleteById(role.id ?: error("cannot delete an unsaved role '${role.name}'"))
    }
}

private fun Role.toJpaEntity(managedPermissions: MutableSet<PermissionJpaEntity>) =
    RoleJpaEntity(
        id = this.id,
        name = this.name,
        description = this.description,
        permissions = managedPermissions,
        unrestricted = this.unrestricted,
        scope = this.scope.name,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        version = this.version,
    )

internal fun RoleJpaEntity.toDomain() =
    Role(
        id = this.id,
        name = this.name,
        description = this.description,
        permissions = this.permissions.mapTo(mutableSetOf()) { it.name },
        unrestricted = this.unrestricted,
        scope = RoleScope.fromString(this.scope) ?: error("role '${this.name}' carries an unknown scope '${this.scope}'"),
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        version = this.version,
    )
