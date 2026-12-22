package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository

import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
internal interface TaskJpaRepository : JpaRepository<TaskJpaEntity, UUID> {
    fun findAllByProjectId(projectId: UUID): List<TaskJpaEntity>

    fun findAllByAttachmentIdsContaining(attachmentId: UUID): List<TaskJpaEntity>

    fun findAllByStatusId(statusId: UUID): List<TaskJpaEntity>

    fun findAllByCategoryIdsContaining(categoryId: UUID): List<TaskJpaEntity>

    @Query("SELECT COALESCE(MAX(t.number), 0) FROM TaskJpaEntity t WHERE t.projectId = :projectId")
    fun highestNumberIn(projectId: UUID): Int
}
