package com.vertyll.veds.projectmanagement.project.domain.repository

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectStatus
import java.util.UUID

interface ProjectStatusRepository {
    fun save(status: ProjectStatus): ProjectStatus

    fun saveAll(statuses: Collection<ProjectStatus>): List<ProjectStatus>

    fun findById(id: UUID): ProjectStatus?

    /** In the order of the board. */
    fun findAllByProjectId(projectId: UUID): List<ProjectStatus>

    fun delete(id: UUID)
}
