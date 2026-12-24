package com.vertyll.veds.projectmanagement.task.application

import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.repository.SprintRepository
import java.util.UUID

internal class InMemorySprintRepository : SprintRepository {
    val stored = linkedMapOf<UUID, Sprint>()

    fun given(sprint: Sprint) = save(sprint)

    override fun save(sprint: Sprint) = sprint.also { stored[it.id] = it }

    override fun findById(id: UUID) = stored[id]

    override fun findAllByProjectId(projectId: UUID) = stored.values.filter { it.projectId == projectId }

    override fun delete(id: UUID) {
        stored.remove(id)
    }
}
