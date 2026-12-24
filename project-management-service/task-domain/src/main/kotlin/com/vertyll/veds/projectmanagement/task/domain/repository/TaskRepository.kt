package com.vertyll.veds.projectmanagement.task.domain.repository

import com.vertyll.veds.projectmanagement.task.domain.model.Task
import java.util.UUID

interface TaskRepository {
    fun save(task: Task): Task

    fun saveAll(tasks: Collection<Task>): List<Task>

    fun findById(id: UUID): Task?

    fun findAllByAttachmentId(attachmentId: UUID): List<Task>

    fun findAllByStatusId(statusId: UUID): List<Task>

    fun findAllByCategoryId(categoryId: UUID): List<Task>

    fun findAllByEpicId(epicId: UUID): List<Task>

    fun findAllBySprintId(sprintId: UUID): List<Task>

    fun highestNumberIn(projectId: UUID): Int

    fun highestRankIn(projectId: UUID): Long?

    fun highestRankBelow(
        projectId: UUID,
        rank: Long,
    ): Long?

    /** Spreads the project's ranks evenly again, keeping their order. */
    fun respaceRanks(projectId: UUID)
}
