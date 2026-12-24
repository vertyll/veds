package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository

import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskLinkJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
internal interface TaskLinkJpaRepository : JpaRepository<TaskLinkJpaEntity, UUID> {
    @Query("SELECT l FROM TaskLinkJpaEntity l WHERE l.sourceId = :taskId OR l.targetId = :taskId")
    fun findAllByTaskId(taskId: UUID): List<TaskLinkJpaEntity>
}
