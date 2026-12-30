package com.vertyll.veds.translation.infrastructure.web.controller

import com.vertyll.veds.shared.web.http.ETagUtils
import com.vertyll.veds.shared.web.paging.PageQuery
import com.vertyll.veds.shared.web.paging.PagedResponse
import com.vertyll.veds.shared.web.paging.TotalCount
import com.vertyll.veds.translation.application.command.ClearOverrideCommand
import com.vertyll.veds.translation.application.command.OverrideTranslationCommand
import com.vertyll.veds.translation.application.dto.TranslationKeyDetailsResponse
import com.vertyll.veds.translation.application.dto.TranslationValueResponse
import com.vertyll.veds.translation.application.port.inbound.command.TranslationCommandUseCase
import com.vertyll.veds.translation.application.port.inbound.query.TranslationQueryUseCase
import com.vertyll.veds.translation.domain.model.TranslationStatus
import com.vertyll.veds.translation.infrastructure.web.dto.OverrideTranslationRequest
import com.vertyll.veds.translation.infrastructure.web.security.CurrentUser
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/admin/translations")
@Tag(name = "Translation administration", description = "Editing the translation catalogue")
@PreAuthorize("@authz.has('TRANSLATIONS_VIEW')")
internal class TranslationAdminController(
    private val commands: TranslationCommandUseCase,
    private val queries: TranslationQueryUseCase,
) {
    @GetMapping("/keys")
    @Operation(summary = "List keys with their values in every language, or those in a status in any of them")
    fun searchKeys(
        @RequestParam(required = false) q: String?,
        @RequestParam("source_service", required = false) sourceService: String?,
        @RequestParam(required = false) status: TranslationStatus?,
        @Valid @ParameterObject page: PageQuery,
        @RequestHeader(TotalCount.PREFER, required = false) prefer: String?,
    ): ResponseEntity<PagedResponse<TranslationKeyDetailsResponse>> {
        val keys = queries.searchKeys(q, sourceService, status, page.toPageRequest(prefer))
        return ResponseEntity.ok(PagedResponse.of(keys))
    }

    @GetMapping("/keys/{key}")
    @Operation(summary = "Get one key with every language")
    fun keyDetails(
        @PathVariable key: String,
    ): ResponseEntity<TranslationKeyDetailsResponse> = ResponseEntity.ok(queries.keyDetails(key))

    @PreAuthorize("@authz.has('TRANSLATIONS_EDIT')")
    @PutMapping("/keys/{key}/languages/{language}")
    @Operation(summary = "Set the translation of one key in one language")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The text cannot be changed.")
    fun override(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable key: String,
        @PathVariable language: String,
        @Valid @RequestBody
        request: OverrideTranslationRequest,
        @RequestHeader(HttpHeaders.IF_MATCH, required = false) ifMatch: String?,
    ): ResponseEntity<TranslationValueResponse> {
        val value =
            commands.override(
                command = OverrideTranslationCommand(key = key, language = language, value = request.text.trim()),
                editor = CurrentUser.idOf(jwt),
                version = ETagUtils.parseIfMatchToVersion(ifMatch),
            )
        return ResponseEntity.ok(value)
    }

    @PreAuthorize("@authz.has('TRANSLATIONS_EDIT')")
    @DeleteMapping("/keys/{key}/languages/{language}")
    @Operation(summary = "Drop an override and fall back to the shipped default")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "The text cannot be changed.")
    fun clearOverride(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable key: String,
        @PathVariable language: String,
    ): ResponseEntity<TranslationValueResponse> {
        val value =
            commands.clearOverride(
                command = ClearOverrideCommand(key = key, language = language),
                editor = CurrentUser.idOf(jwt),
            )
        return ResponseEntity.ok(value)
    }
}
