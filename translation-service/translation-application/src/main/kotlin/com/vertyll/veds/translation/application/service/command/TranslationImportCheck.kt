package com.vertyll.veds.translation.application.service.command

import com.vertyll.veds.translation.application.command.ImportedRowCommand
import com.vertyll.veds.translation.application.dto.RejectedTranslationResponse
import com.vertyll.veds.translation.domain.error.TranslationError
import com.vertyll.veds.translation.domain.model.LanguageTag
import com.vertyll.veds.translation.domain.model.TranslationValue

/** Finds everything that is wrong with the rows of a spreadsheet, so that the file is corrected once, not row by row. */
internal class TranslationImportCheck(
    private val catalogue: ImportedCatalogue,
) {
    fun rejectionsOf(rows: List<ImportedRowCommand>): List<RejectedTranslationResponse> {
        val seen = mutableSetOf<String>()
        return rows.flatMap { row -> rejectionsOf(row = row, repeated = !seen.add(row.key)) }
    }

    private fun rejectionsOf(
        row: ImportedRowCommand,
        repeated: Boolean,
    ): List<RejectedTranslationResponse> {
        val key = catalogue.keyOf(row)
        return when {
            repeated -> listOf(rejected(row = row, error = TranslationError.IMPORT_DUPLICATE_KEY))
            key == null -> listOf(rejected(row = row, error = TranslationError.KEY_NOT_FOUND, params = mapOf("key" to row.key)))
            else -> catalogue.changesIn(row).mapNotNull { (current, text) -> rejectionOf(row, key.locked, current, text) }
        }
    }

    private fun rejectionOf(
        row: ImportedRowCommand,
        locked: Boolean,
        current: TranslationValue,
        text: String,
    ): RejectedTranslationResponse? =
        when {
            locked -> {
                rejected(row = row, language = current.language, error = TranslationError.KEY_LOCKED, params = mapOf("key" to row.key))
            }

            text.isEmpty() -> {
                current.defaultValue?.let {
                    rejected(row = row, language = current.language, error = TranslationError.VALUE_REQUIRED)
                }
            }

            else -> {
                TranslationTextCheck.refusalOf(current = current, valuesOfKey = catalogue.valuesOf(row), text = text)?.let { refusal ->
                    RejectedTranslationResponse(
                        row = row.number,
                        key = row.key,
                        language = current.language.value,
                        code = refusal.error.key,
                        params = refusal.params,
                    )
                }
            }
        }

    private fun rejected(
        row: ImportedRowCommand,
        error: TranslationError,
        language: LanguageTag? = null,
        params: Map<String, Any> = emptyMap(),
    ) = RejectedTranslationResponse(row = row.number, key = row.key, language = language?.value, code = error.key, params = params)
}
