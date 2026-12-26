package com.vertyll.veds.translation.infrastructure.persistence.repository

import com.vertyll.veds.translation.infrastructure.persistence.entity.RolePermissionsJpaEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
internal interface RolePermissionsJpaRepository : JpaRepository<RolePermissionsJpaEntity, String> {
    /** Reads the row for a change that depends on its version, so no other change slips in between. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RolePermissionsJpaEntity r WHERE r.roleName = :roleName")
    fun findForUpdate(roleName: String): RolePermissionsJpaEntity?
}
