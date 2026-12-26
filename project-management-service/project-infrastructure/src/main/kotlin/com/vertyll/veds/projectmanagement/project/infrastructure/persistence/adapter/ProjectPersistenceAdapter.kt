package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.adapter

import com.vertyll.veds.projectmanagement.project.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.project.domain.model.PageResult
import com.vertyll.veds.projectmanagement.project.domain.model.Project
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSearchCriteria
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortField
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortOrder
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRepository
import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.entity.ProjectJpaEntity
import com.vertyll.veds.projectmanagement.project.infrastructure.persistence.repository.ProjectJpaRepository
import org.springframework.data.domain.Sort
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

    override fun search(
        criteria: ProjectSearchCriteria,
        pageRequest: PageRequest,
    ): PageResult<Project> {
        val page =
            repository.search(
                requesterId = criteria.requesterId,
                searchTerm = criteria.searchTerm,
                typeId = criteria.typeId,
                onlyActive = criteria.onlyActive,
                ownedOnly = criteria.ownedOnly,
                pageable =
                    OffsetPageRequest(
                        offset = pageRequest.offset,
                        limit = pageRequest.limit,
                        sort = criteria.toSort(),
                    ),
            )

        return PageResult(
            content = page.content.map { it.toDomain() },
            offset = pageRequest.offset,
            limit = pageRequest.limit,
            totalElements = page.totalElements,
        )
    }

    override fun existsById(id: UUID): Boolean = repository.existsById(id)
}

private fun ProjectSearchCriteria.toSort(): Sort {
    val order = sort.ifEmpty { listOf(ProjectSortOrder(ProjectSortField.CREATED_AT, descending = true)) }
    return Sort.by(order.map { it.toSpring() } + Sort.Order.asc("id"))
}

private fun ProjectSortOrder.toSpring(): Sort.Order {
    val property =
        when (field) {
            ProjectSortField.NAME -> "name"
            ProjectSortField.CREATED_AT -> "createdAt"
            ProjectSortField.UPDATED_AT -> "updatedAt"
        }
    return if (descending) Sort.Order.desc(property) else Sort.Order.asc(property)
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
