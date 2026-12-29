package com.vertyll.veds.file.infrastructure.config

import com.vertyll.veds.file.domain.model.FileScope
import com.vertyll.veds.shared.web.openapi.OpenEnumerations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

/** What the description of the API cannot read from the code. */
@Configuration(proxyBeanMethods = false)
internal class ApiDescriptionConfig {
    @Bean
    fun openEnumerations() = OpenEnumerations(FileScope::class)
}
