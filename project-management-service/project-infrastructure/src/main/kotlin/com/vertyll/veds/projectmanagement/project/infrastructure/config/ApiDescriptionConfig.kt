package com.vertyll.veds.projectmanagement.project.infrastructure.config

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectTypeCode
import com.vertyll.veds.shared.web.openapi.OpenEnumerations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** What the description of the API cannot read from the code. */
@Configuration(proxyBeanMethods = false)
internal class ApiDescriptionConfig {
    @Bean
    fun projectOpenEnumerations() = OpenEnumerations(ProjectTypeCode::class)
}
