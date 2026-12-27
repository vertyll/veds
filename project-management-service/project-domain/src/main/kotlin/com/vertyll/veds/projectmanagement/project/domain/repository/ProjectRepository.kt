package com.vertyll.veds.projectmanagement.project.domain.repository

import com.vertyll.veds.projectmanagement.project.domain.model.Project
import java.util.UUID

interface ProjectRepository {
    fun save(project: Project): Project

    fun findById(id: UUID): Project?

    fun findAllByIds(ids: Collection<UUID>): List<Project>

    fun existsById(id: UUID): Boolean
}
