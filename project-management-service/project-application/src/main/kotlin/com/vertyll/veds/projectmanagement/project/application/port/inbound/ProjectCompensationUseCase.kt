package com.vertyll.veds.projectmanagement.project.application.port.inbound

import com.vertyll.veds.projectmanagement.project.application.saga.model.ProjectCompensationCommand

fun interface ProjectCompensationUseCase {
    fun compensate(command: ProjectCompensationCommand)
}
