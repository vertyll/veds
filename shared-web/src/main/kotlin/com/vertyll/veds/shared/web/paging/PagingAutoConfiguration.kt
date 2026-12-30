package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import jakarta.servlet.http.HttpServletRequest
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.convert.converter.Converter
import tools.jackson.databind.JacksonModule
import tools.jackson.databind.module.SimpleModule

/** Reads and writes the cursors of a service that gives lists in pages, which is one that sets `application.paging`. */
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty("application.paging.cursor-key")
@EnableConfigurationProperties(PagingProperties::class)
internal class PagingAutoConfiguration(
    private val properties: PagingProperties,
) {
    private val seal = CursorSeal(properties)

    /** Names what a service creates. */
    @Bean
    fun publicAddress(): PublicAddress = PublicAddress(properties)

    /** Tells a cache what the total of a page depends on. */
    @Bean
    fun preferenceAdvice(): PreferenceAdvice = PreferenceAdvice()

    /** Opens the `cursor` of a request. */
    @Bean
    fun cursorReader(request: HttpServletRequest): Converter<String, PageCursor> = CursorReader(seal, request)

    /** Writes the links of a page. */
    @Bean
    fun cursorModule(
        address: PublicAddress,
        request: HttpServletRequest,
    ): JacksonModule = SimpleModule("cursors").addSerializer(CursorWriter(seal, address, request))
}
