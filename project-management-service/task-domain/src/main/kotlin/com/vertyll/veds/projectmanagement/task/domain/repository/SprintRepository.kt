package com.vertyll.veds.projectmanagement.task.domain.repository

import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import java.util.UUID

interface SprintRepository {
    fun save(sprint: Sprint): Sprint

    fun findById(id: UUID): Sprint?

    /** In the order they were created. */
    fun findAllByProjectId(projectId: UUID): List<Sprint>

    fun delete(id: UUID)
}
