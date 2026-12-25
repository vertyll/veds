package com.vertyll.veds.translation.application.service.query

import com.vertyll.veds.translation.application.ENGLISH
import com.vertyll.veds.translation.application.InMemoryKeyRepository
import com.vertyll.veds.translation.application.InMemoryValueRepository
import com.vertyll.veds.translation.application.POLISH
import com.vertyll.veds.translation.domain.model.TranslationKey
import com.vertyll.veds.translation.domain.model.TranslationValue
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class TranslationExportServiceTest {
    private val keys = InMemoryKeyRepository()
    private val values = InMemoryValueRepository()

    private val service = TranslationExportService(keys, values)

    @Test
    fun `a row holds the text shown in each language, by key`() {
        keys.given(
            TranslationKey(key = "b.key", sourceService = "file-service"),
            TranslationKey(key = "a.key", sourceService = "file-service", description = "On a button"),
        )
        values.given(
            TranslationValue(key = "a.key", language = ENGLISH, defaultValue = "Save", overrideValue = "Keep"),
            TranslationValue(key = "a.key", language = POLISH, defaultValue = "Zapisz"),
        )

        val rows = service.exportRows()

        assertEquals(listOf("a.key", "b.key"), rows.map { it.key })
        assertEquals(mapOf("en" to "Keep", "pl" to "Zapisz"), rows.first().values)
        assertEquals(emptyMap(), rows.last().values)
    }
}
