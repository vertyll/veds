package com.vertyll.veds.translation.infrastructure.spreadsheet

import com.vertyll.veds.sharederror.ApiException
import com.vertyll.veds.translation.application.command.ImportedRowCommand
import com.vertyll.veds.translation.application.dto.ExportRowResponse
import com.vertyll.veds.translation.domain.error.TranslationError
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

internal class TranslationSpreadsheetTest {
    private val spreadsheet = TranslationSpreadsheet()
    private val languages = listOf("pl", "en")

    private fun row(
        key: String,
        description: String? = null,
        values: Map<String, String>,
    ) = ExportRowResponse(key, "file-service", description, values, emptyMap())

    @Test
    fun `what was exported reads back with its row numbers, a missing translation as an empty text`() {
        val written =
            spreadsheet.write(
                languages,
                listOf(
                    row("task.not_found", "Shown on a 404", mapOf("pl" to "Nie znaleziono", "en" to "Not found")),
                    row("task.archived", values = mapOf("pl" to "Zarchiwizowano")),
                ),
            )

        assertEquals(
            listOf(
                ImportedRowCommand(2, "task.not_found", mapOf("pl" to "Nie znaleziono", "en" to "Not found")),
                ImportedRowCommand(3, "task.archived", mapOf("pl" to "Zarchiwizowano", "en" to "")),
            ),
            spreadsheet.read(ByteArrayInputStream(written), languages),
        )
    }

    @Test
    fun `a sheet with other columns is refused, naming those it must have`() {
        val polishOnly = spreadsheet.write(listOf("pl"), emptyList())

        val refused = assertFailsWith<ApiException> { spreadsheet.read(ByteArrayInputStream(polishOnly), languages) }

        assertEquals(TranslationError.IMPORT_WRONG_COLUMNS, refused.error)
        assertEquals("key, service, description, pl, en", refused.params["expected"])
    }

    @Test
    fun `a file that is no spreadsheet is refused`() {
        val refused = assertFailsWith<ApiException> { spreadsheet.read(ByteArrayInputStream("key;pl;en".toByteArray()), languages) }

        assertEquals(TranslationError.IMPORT_MALFORMED, refused.error)
    }
}
