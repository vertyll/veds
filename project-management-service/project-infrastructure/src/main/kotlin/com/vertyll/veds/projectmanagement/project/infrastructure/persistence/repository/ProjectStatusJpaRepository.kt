package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.repository

import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.entity.ProjectStatusJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
internal interface ProjectStatusJpaRepository : JpaRepository<ProjectStatusJpaEntity, UUID> {
    fun findAllByProjectIdOrderByPosition(projectId: UUID): List<ProjectStatusJpaEntity>
}
