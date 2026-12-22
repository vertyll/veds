package com.vertyll.veds.projectmanagement.project.infrastructure.event

import com.vertyll.veds.projectmanagement.project.application.port.outbound.ProjectModuleEventPort
import com.vertyll.veds.projectmanagement.project.domain.event.ProjectModuleEvent
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

@Component
internal class SpringProjectModuleEventAdapter(
    private val events: ApplicationEventPublisher,
) : ProjectModuleEventPort {
    override fun publish(event: ProjectModuleEvent) = events.publishEvent(event)
}
