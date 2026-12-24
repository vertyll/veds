package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.adapter

import com.vertyll.veds.projectmanagement.task.domain.model.TaskLink
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskLinkRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskLinkJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.TaskLinkJpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class TaskLinkPersistenceAdapter(
    private val repository: TaskLinkJpaRepository,
) : TaskLinkRepository {
    override fun save(link: TaskLink): TaskLink =
        repository
            .save(
                TaskLinkJpaEntity(
                    id = link.id,
                    sourceId = link.sourceId,
                    targetId = link.targetId,
                    type = link.type,
                    createdAt = link.createdAt,
                ),
            ).toDomain()

    override fun findById(id: UUID): TaskLink? = repository.findByIdOrNull(id)?.toDomain()

    override fun findAllByTaskId(taskId: UUID): List<TaskLink> = repository.findAllByTaskId(taskId).map { it.toDomain() }

    override fun delete(id: UUID) = repository.deleteById(id)

    private fun TaskLinkJpaEntity.toDomain() =
        TaskLink(id = id, sourceId = sourceId, targetId = targetId, type = type, createdAt = createdAt)
}
