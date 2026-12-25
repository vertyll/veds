package com.vertyll.veds.translation.application.service.query

import com.vertyll.veds.translation.application.dto.ExportRowResponse
import com.vertyll.veds.translation.application.port.inbound.query.TranslationExportUseCase
import com.vertyll.veds.translation.domain.repository.TranslationKeyRepository
import com.vertyll.veds.translation.domain.repository.TranslationValueRepository

class TranslationExportService(
    private val keyRepository: TranslationKeyRepository,
    private val valueRepository: TranslationValueRepository,
) : TranslationExportUseCase {
    override fun exportRows(): List<ExportRowResponse> {
        val keys = keyRepository.findAll().sortedBy { it.key }
        val valuesByKey = valueRepository.findAllForKeys(keys.map { it.key }).groupBy { it.key }

        return keys.map { key ->
            val values = valuesByKey[key.key].orEmpty()
            ExportRowResponse(
                key = key.key,
                sourceService = key.sourceService,
                description = key.description,
                values = values.mapNotNull { v -> v.effectiveValue?.let { v.language.value to it } }.toMap(),
                defaultValues = values.mapNotNull { v -> v.defaultValue?.let { v.language.value to it } }.toMap(),
            )
        }
    }
}
