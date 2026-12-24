package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository

import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
internal interface TaskJpaRepository : JpaRepository<TaskJpaEntity, UUID> {
    fun findAllByEpicId(epicId: UUID): List<TaskJpaEntity>

    fun findAllBySprintId(sprintId: UUID): List<TaskJpaEntity>

    fun findAllByAttachmentIdsContaining(attachmentId: UUID): List<TaskJpaEntity>

    fun findAllByStatusId(statusId: UUID): List<TaskJpaEntity>

    fun findAllByCategoryIdsContaining(categoryId: UUID): List<TaskJpaEntity>

    @Query("SELECT COALESCE(MAX(t.number), 0) FROM TaskJpaEntity t WHERE t.projectId = :projectId")
    fun highestNumberIn(projectId: UUID): Int

    @Query("SELECT MAX(t.rank) FROM TaskJpaEntity t WHERE t.projectId = :projectId")
    fun highestRankIn(projectId: UUID): Long?

    @Query("SELECT MAX(t.rank) FROM TaskJpaEntity t WHERE t.projectId = :projectId AND t.rank < :rank")
    fun highestRankBelow(
        projectId: UUID,
        rank: Long,
    ): Long?

    // Native, as JPQL has no window functions; the versions stay, since the order is no edit of a task.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        value = """
            UPDATE task
            SET rank = spread.place * :step
            FROM (
                SELECT id, ROW_NUMBER() OVER (ORDER BY rank, number) AS place
                FROM task
                WHERE project_id = :projectId
            ) spread
            WHERE task.id = spread.id
        """,
        nativeQuery = true,
    )
    fun respaceRanks(
        projectId: UUID,
        step: Long,
    )
}
