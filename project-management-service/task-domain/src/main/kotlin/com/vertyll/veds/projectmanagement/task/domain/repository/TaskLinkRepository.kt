package com.vertyll.veds.projectmanagement.task.domain.repository

import com.vertyll.veds.projectmanagement.task.domain.model.TaskLink
import java.util.UUID

interface TaskLinkRepository {
    fun save(link: TaskLink): TaskLink

    fun findById(id: UUID): TaskLink?

    /** Links the task is either end of. */
    fun findAllByTaskId(taskId: UUID): List<TaskLink>

    fun delete(id: UUID)
}
