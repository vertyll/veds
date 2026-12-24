package com.vertyll.veds.projectmanagement.task.application.service

import com.vertyll.veds.projectmanagement.task.application.port.inbound.ProjectLabelChangeUseCase
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import java.util.UUID

class ProjectLabelChangeService(
    private val taskRepository: TaskRepository,
) : ProjectLabelChangeUseCase {
    override fun statusRemoved(statusId: UUID) {
        val tasks = taskRepository.findAllByStatusId(statusId)
        if (tasks.isNotEmpty()) {
            taskRepository.saveAll(tasks.map { it.moveTo(null) })
        }
    }

    override fun statusCompletionChanged(
        statusId: UUID,
        completed: Boolean,
    ) {
        val tasks = taskRepository.findAllByStatusId(statusId).filter { it.isCompleted != completed }
        if (tasks.isNotEmpty()) {
            taskRepository.saveAll(tasks.map { it.markCompleted(completed) })
        }
    }

    override fun categoryRemoved(categoryId: UUID) {
        val tasks = taskRepository.findAllByCategoryId(categoryId)
        if (tasks.isNotEmpty()) {
            taskRepository.saveAll(tasks.map { it.withoutCategory(categoryId) })
        }
    }
}
