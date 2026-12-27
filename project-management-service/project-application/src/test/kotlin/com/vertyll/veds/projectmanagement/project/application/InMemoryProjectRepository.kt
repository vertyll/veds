package com.vertyll.veds.projectmanagement.project.application

import com.vertyll.veds.projectmanagement.project.domain.model.Project
import com.vertyll.veds.projectmanagement.project.domain.repository.ProjectRepository
import java.util.UUID

internal class InMemoryProjectRepository : ProjectRepository {
    val stored = linkedMapOf<UUID, Project>()

    fun given(vararg projects: Project) = projects.forEach { stored[it.id] = it }

    override fun save(project: Project) = project.also { stored[it.id] = it }

    override fun findById(id: UUID) = stored[id]

    override fun findAllByIds(ids: Collection<UUID>) = ids.mapNotNull { stored[it] }

    override fun existsById(id: UUID) = stored.containsKey(id)
}
