package com.vertyll.veds.translation.infrastructure.web.controller

import com.vertyll.veds.shared.web.security.PublicEndpoint
import com.vertyll.veds.translation.application.dto.LanguageResponse
import com.vertyll.veds.translation.application.dto.ListResponse
import com.vertyll.veds.translation.application.port.inbound.query.TranslationQueryUseCase
import com.vertyll.veds.translation.infrastructure.web.dto.CatalogueResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.headers.Header
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.CacheControl
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/translations")
@Tag(name = "Translations", description = "Public translation catalogue")
@PublicEndpoint("the sign-in screen needs its catalogue before anyone has a token")
internal class TranslationController(
    private val queries: TranslationQueryUseCase,
) {
    /** A client asks each time whether the texts have changed, so that a changed one is not shown as it was. */
    @GetMapping("/{language}")
    @Operation(summary = "Get every effective translation for one language")
    @ApiResponse(
        responseCode = "200",
        description = "The texts of the language.",
        useReturnTypeSchema = true,
        headers = [
            Header(name = HttpHeaders.ETAG, description = "Changes with the texts.", schema = Schema(type = "string")),
            Header(
                name = HttpHeaders.CACHE_CONTROL,
                description = "Always no-cache: ask each time, with If-None-Match.",
                schema = Schema(type = "string"),
            ),
        ],
    )
    @ApiResponse(responseCode = "304", description = "The texts are as the client has them.", content = [Content()])
    fun snapshot(
        @PathVariable language: String,
    ): ResponseEntity<CatalogueResponse> {
        val snapshot = queries.snapshot(language)

        return ResponseEntity
            .ok()
            .eTag("W/\"${snapshot.version}\"")
            .cacheControl(CacheControl.noCache())
            .body(CatalogueResponse(snapshot.language, snapshot.entries))
    }

    @GetMapping("/languages")
    @Operation(summary = "List the languages the application offers")
    fun languages(): ResponseEntity<ListResponse<LanguageResponse>> = ResponseEntity.ok(ListResponse(queries.languages()))
}
