package com.vertyll.veds.projectmanagement.project.application

import com.vertyll.veds.projectmanagement.project.application.port.outbound.ProjectModuleEventPort
import com.vertyll.veds.projectmanagement.project.domain.event.ProjectModuleEvent

internal class RecordingModuleEvents : ProjectModuleEventPort {
    val published = mutableListOf<ProjectModuleEvent>()

    override fun publish(event: ProjectModuleEvent) {
        published += event
    }
}
