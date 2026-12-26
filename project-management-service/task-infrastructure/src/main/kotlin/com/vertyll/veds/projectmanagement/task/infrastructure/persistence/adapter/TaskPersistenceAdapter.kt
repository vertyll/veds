package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.adapter

import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPlan
import com.vertyll.veds.projectmanagement.task.domain.model.TaskRank
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.TaskJpaRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.util.UUID

@Component
internal class TaskPersistenceAdapter(
    private val repository: TaskJpaRepository,
) : TaskRepository {
    override fun save(task: Task): Task = repository.saveAndFlush(task.toJpaEntity()).toDomain()

    override fun saveAll(tasks: Collection<Task>): List<Task> =
        repository.saveAllAndFlush(tasks.map { it.toJpaEntity() }).map { it.toDomain() }

    override fun findById(id: UUID): Task? = repository.findByIdOrNull(id)?.toDomain()

    override fun findAllByAttachmentId(attachmentId: UUID): List<Task> =
        repository.findAllByAttachmentIdsContaining(attachmentId).map { it.toDomain() }

    override fun findAllByStatusId(statusId: UUID): List<Task> = repository.findAllByStatusId(statusId).map { it.toDomain() }

    override fun findAllByCategoryId(categoryId: UUID): List<Task> =
        repository.findAllByCategoryIdsContaining(categoryId).map { it.toDomain() }

    override fun findAllByEpicId(epicId: UUID): List<Task> = repository.findAllByEpicId(epicId).map { it.toDomain() }

    override fun findAllBySprintId(sprintId: UUID): List<Task> = repository.findAllBySprintId(sprintId).map { it.toDomain() }

    override fun highestRankIn(projectId: UUID): Long? = repository.highestRankIn(projectId)

    override fun highestRankBelow(
        projectId: UUID,
        rank: Long,
    ): Long? = repository.highestRankBelow(projectId, rank)

    override fun respaceRanks(projectId: UUID) = repository.respaceRanks(projectId, TaskRank.STEP)

    override fun highestNumberIn(projectId: UUID): Int = repository.highestNumberIn(projectId)
}

private fun Task.toJpaEntity() =
    TaskJpaEntity(
        id = this.id,
        projectId = this.projectId,
        number = this.number,
        name = this.name,
        description = this.description,
        workedMinutes = this.workedMinutes,
        priority = this.priority,
        type = this.plan.type,
        epicId = this.plan.epicId,
        sprintId = this.plan.sprintId,
        storyPoints = this.plan.storyPoints,
        estimateMinutes = this.plan.estimateMinutes,
        dueDate = this.plan.dueDate,
        rank = this.rank,
        completedAt = this.completedAt,
        statusId = this.statusId,
        categoryIds = this.categoryIds.toMutableSet(),
        assigneeIds = this.assigneeIds.toMutableSet(),
        attachmentIds = this.attachmentIds.toMutableSet(),
        accessRoleId = this.accessRoleId,
        createdBy = this.createdBy,
        isActive = this.isActive,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        version = this.version,
    )

internal fun TaskJpaEntity.toDomain() =
    Task(
        id = this.id,
        projectId = this.projectId,
        number = this.number,
        name = this.name,
        description = this.description,
        workedMinutes = this.workedMinutes,
        priority = this.priority,
        plan =
            TaskPlan(
                type = this.type,
                epicId = this.epicId,
                sprintId = this.sprintId,
                storyPoints = this.storyPoints,
                estimateMinutes = this.estimateMinutes,
                dueDate = this.dueDate,
            ),
        rank = this.rank,
        completedAt = this.completedAt,
        statusId = this.statusId,
        categoryIds = this.categoryIds.toSet(),
        assigneeIds = this.assigneeIds.toSet(),
        attachmentIds = this.attachmentIds.toSet(),
        accessRoleId = this.accessRoleId,
        createdBy = this.createdBy,
        isActive = this.isActive,
        createdAt = this.createdAt,
        updatedAt = this.updatedAt,
        version = this.version,
    )
