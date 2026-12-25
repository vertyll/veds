package com.vertyll.veds.translation.application.service.command

import com.vertyll.veds.translation.application.command.ImportedRowCommand
import com.vertyll.veds.translation.domain.model.LanguageTag
import com.vertyll.veds.translation.domain.model.TranslationKey
import com.vertyll.veds.translation.domain.model.TranslationValue

/** What is stored for the keys a spreadsheet names. */
internal class ImportedCatalogue(
    private val keys: Map<String, TranslationKey>,
    private val values: Map<Pair<String, LanguageTag>, TranslationValue>,
    private val languages: List<LanguageTag>,
) {
    fun keyOf(row: ImportedRowCommand): TranslationKey? = keys[row.key]

    fun valuesOf(row: ImportedRowCommand): List<TranslationValue> = languages.mapNotNull { values[row.key to it] }

    /** The stored values the row words differently, each with its new text. */
    fun changesIn(row: ImportedRowCommand): List<Pair<TranslationValue, String>> =
        languages
            .map { tag -> (values[row.key to tag] ?: TranslationValue(key = row.key, language = tag)) to row.values[tag.value].orEmpty() }
            .filter { (current, text) -> current.effectiveValue.orEmpty().trim() != text }
}
