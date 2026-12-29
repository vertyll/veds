package com.vertyll.veds.template.infrastructure.web.controller

import com.vertyll.veds.template.application.dto.TemplateResponse
import com.vertyll.veds.template.application.port.inbound.command.TemplateCommandUseCase
import com.vertyll.veds.template.infrastructure.web.dto.CreateTemplateRequest
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "Templates", description = "Creating templates")
@RequestMapping("/templates")
@PreAuthorize("isAuthenticated()")
internal class TemplateController(
    private val templateCommands: TemplateCommandUseCase,
) {
    @PostMapping
    @Operation(summary = "Create a template")
    @ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true)
    fun create(
        @Valid @RequestBody
        request: CreateTemplateRequest,
    ): ResponseEntity<TemplateResponse> {
        val template = templateCommands.processTemplateWithSaga(request.toCommand())
        return ResponseEntity.status(HttpStatus.CREATED).body(TemplateResponse.from(template))
    }
}
