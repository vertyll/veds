package com.vertyll.veds.projectmanagement.project.application.port.outbound

import com.vertyll.veds.projectmanagement.project.domain.event.ProjectModuleEvent

/** Tells the other modules of this service; they react before the caller's transaction commits, or it does not commit. */
fun interface ProjectModuleEventPort {
    fun publish(event: ProjectModuleEvent)
}
