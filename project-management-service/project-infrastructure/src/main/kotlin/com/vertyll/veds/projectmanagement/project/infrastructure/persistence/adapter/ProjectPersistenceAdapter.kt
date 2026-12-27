package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.adapter

import com.vertyll.veds.projectmanagement.project.domain.model.Project
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRepository
import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.entity.ProjectJpaEntity
import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.repository.ProjectJpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class ProjectPersistenceAdapter(
    private val repository: ProjectJpaRepository,
) : ProjectRepository {
    override fun save(project: Project): Project = repository.save(project.toJpaEntity()).toDomain()

    override fun findById(id: UUID): Project? = repository.findByIdOrNull(id)?.toDomain()

    override fun findAllByIds(ids: Collection<UUID>): List<Project> =
        if (ids.isEmpty()) emptyList() else repository.findAllById(ids).map { it.toDomain() }

    override fun existsById(id: UUID): Boolean = repository.existsById(id)
}

private fun Project.toJpaEntity() =
    ProjectJpaEntity(
        id = this.id,
        name = this.name,
        description = this.description,
        iconFileId = this.iconFileId,
        typeId = this.typeId,
        ownerId = this.ownerId,
        hiddenWorkLogEnabled = this.hiddenWorkLogEnabled,
        workLogDescriptionRequired = this.workLogDescriptionRequired,
        estimationUnit = this.estimationUnit,
        isActive = this.isActive,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        version = this.version,
    )

internal fun ProjectJpaEntity.toDomain() =
    Project(
        id = this.id,
        name = this.name,
        description = this.description,
        iconFileId = this.iconFileId,
        typeId = this.typeId,
        ownerId = this.ownerId,
        hiddenWorkLogEnabled = this.hiddenWorkLogEnabled,
        workLogDescriptionRequired = this.workLogDescriptionRequired,
        estimationUnit = this.estimationUnit,
        isActive = this.isActive,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        version = this.version,
    )
