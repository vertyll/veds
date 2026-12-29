package com.vertyll.veds.projectmanagement.task.infrastructure.config

import com.vertyll.veds.projectmanagement.task.domain.model.TaskLinkType
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPermission
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.shared.web.openapi.OpenEnumerations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** What the description of the API cannot read from the code. */
@Configuration(proxyBeanMethods = false)
internal class TaskApiDescriptionConfig {
    @Bean
    fun taskOpenEnumerations() = OpenEnumerations(TaskType::class, TaskPriority::class, TaskLinkType::class, TaskPermission::class)
}
