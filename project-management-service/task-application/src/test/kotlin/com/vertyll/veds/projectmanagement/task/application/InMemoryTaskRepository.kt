package com.vertyll.veds.projectmanagement.task.application

import com.vertyll.veds.projectmanagement.task.domain.model.Task
import com.vertyll.veds.projectmanagement.task.domain.model.TaskRank
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import java.util.UUID

internal class InMemoryTaskRepository : TaskRepository {
    val stored = linkedMapOf<UUID, Task>()

    fun given(vararg tasks: Task) = tasks.forEach { stored[it.id] = it }

    override fun save(task: Task) = task.also { stored[it.id] = it }

    override fun saveAll(tasks: Collection<Task>) = tasks.map { save(it) }

    override fun highestNumberIn(projectId: UUID) = stored.values.filter { it.projectId == projectId }.maxOfOrNull { it.number } ?: 0

    override fun findById(id: UUID) = stored[id]

    override fun findAllByEpicId(epicId: UUID) = stored.values.filter { it.plan.epicId == epicId }

    override fun findAllBySprintId(sprintId: UUID) = stored.values.filter { it.plan.sprintId == sprintId }

    override fun highestRankIn(projectId: UUID) = stored.values.filter { it.projectId == projectId }.maxOfOrNull { it.rank }

    override fun highestRankBelow(
        projectId: UUID,
        rank: Long,
    ) = stored.values.filter { it.projectId == projectId && it.rank < rank }.maxOfOrNull { it.rank }

    override fun respaceRanks(projectId: UUID) =
        stored.values
            .filter { it.projectId == projectId }
            .sortedBy { it.rank }
            .forEachIndexed { place, task -> save(task.rankAt((place + 1) * TaskRank.STEP)) }

    override fun findAllByAttachmentId(attachmentId: UUID) = stored.values.filter { attachmentId in it.attachmentIds }

    override fun findAllByStatusId(statusId: UUID) = stored.values.filter { it.statusId == statusId }

    override fun findAllByCategoryId(categoryId: UUID) = stored.values.filter { categoryId in it.categoryIds }
}
