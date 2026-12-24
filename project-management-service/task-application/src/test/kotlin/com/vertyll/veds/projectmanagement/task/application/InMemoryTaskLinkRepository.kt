package com.vertyll.veds.projectmanagement.task.application

import com.vertyll.veds.projectmanagement.task.domain.model.TaskLink
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskLinkRepository
import java.util.UUID

internal class InMemoryTaskLinkRepository : TaskLinkRepository {
    val stored = linkedMapOf<UUID, TaskLink>()

    override fun save(link: TaskLink) = link.also { stored[it.id] = it }

    override fun findById(id: UUID) = stored[id]

    override fun findAllByTaskId(taskId: UUID) = stored.values.filter { it.sourceId == taskId || it.targetId == taskId }

    override fun delete(id: UUID) {
        stored.remove(id)
    }
}
