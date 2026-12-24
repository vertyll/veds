package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository

import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.SprintJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
internal interface SprintJpaRepository : JpaRepository<SprintJpaEntity, UUID> {
    fun findAllByProjectIdOrderByCreatedAt(projectId: UUID): List<SprintJpaEntity>
}
