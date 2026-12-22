package com.vertyll.veds.projectmanagement.task.application.service

import com.vertyll.veds.projectmanagement.task.application.port.inbound.ProjectLabelRemovalUseCase
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import java.util.UUID

class ProjectLabelRemovalService(
    private val taskRepository: TaskRepository,
) : ProjectLabelRemovalUseCase {
    override fun statusRemoved(statusId: UUID) {
        val tasks = taskRepository.findAllByStatusId(statusId)
        if (tasks.isNotEmpty()) {
            taskRepository.saveAll(tasks.map { it.moveTo(null) })
        }
    }

    override fun categoryRemoved(categoryId: UUID) {
        val tasks = taskRepository.findAllByCategoryId(categoryId)
        if (tasks.isNotEmpty()) {
            taskRepository.saveAll(tasks.map { it.withoutCategory(categoryId) })
        }
    }
}
