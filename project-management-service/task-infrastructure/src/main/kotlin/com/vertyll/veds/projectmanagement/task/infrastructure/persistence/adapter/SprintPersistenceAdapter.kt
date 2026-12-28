package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.adapter

import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.model.SprintOutcome
import com.vertyll.veds.projectmanagement.task.domain.repository.SprintRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.SprintJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.SprintOutcomeEmbeddable
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.SprintJpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class SprintPersistenceAdapter(
    private val repository: SprintJpaRepository,
) : SprintRepository {
    override fun save(sprint: Sprint): Sprint = repository.saveAndFlush(sprint.toJpaEntity()).toDomain()

    override fun findById(id: UUID): Sprint? = repository.findByIdOrNull(id)?.toDomain()

    override fun findAllByProjectId(projectId: UUID): List<Sprint> =
        repository.findAllByProjectIdOrderByCreatedAt(projectId).map { it.toDomain() }

    override fun delete(id: UUID) = repository.deleteById(id)
}

private fun Sprint.toJpaEntity() =
    SprintJpaEntity(
        id = id,
        projectId = projectId,
        name = name,
        goal = goal,
        startDate = startDate,
        endDate = endDate,
        state = state,
        committedPoints = committedPoints,
        outcome =
            outcome?.let { reached ->
                SprintOutcomeEmbeddable(
                    totalTasks = reached.totalTasks,
                    completedTasks = reached.completedTasks,
                    totalPoints = reached.totalPoints,
                    completedPoints = reached.completedPoints,
                )
            },
        completedAt = completedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        version = version,
    )

private fun SprintJpaEntity.toDomain() =
    Sprint(
        id = id,
        projectId = projectId,
        name = name,
        goal = goal,
        startDate = startDate,
        endDate = endDate,
        state = state,
        committedPoints = committedPoints,
        outcome =
            outcome?.let { reached ->
                SprintOutcome(
                    totalTasks = reached.totalTasks,
                    completedTasks = reached.completedTasks,
                    totalPoints = reached.totalPoints,
                    completedPoints = reached.completedPoints,
                )
            },
        completedAt = completedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        version = version,
    )
