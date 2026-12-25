package com.vertyll.veds.translation.infrastructure.spreadsheet

import com.vertyll.veds.sharederror.ApiException
import com.vertyll.veds.translation.application.command.ImportedRowCommand
import com.vertyll.veds.translation.application.dto.ExportRowResponse
import com.vertyll.veds.translation.domain.error.TranslationError
import org.apache.poi.ooxml.POIXMLException
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.xssf.streaming.SXSSFWorkbook
import org.springframework.stereotype.Component
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

@Component
internal class TranslationSpreadsheet {
    fun write(
        languages: List<String>,
        rows: List<ExportRowResponse>,
    ): ByteArray {
        SXSSFWorkbook(ROW_WINDOW).use { workbook ->
            val sheet = workbook.createSheet(SHEET_NAME)

            val headerRow = sheet.createRow(0)
            headersFor(languages).forEachIndexed { index, header -> headerRow.createCell(index).setCellValue(header) }

            rows.forEachIndexed { rowIndex, row ->
                val sheetRow = sheet.createRow(rowIndex + 1)
                sheetRow.createCell(KEY_COLUMN).setCellValue(row.key)
                sheetRow.createCell(1).setCellValue(row.sourceService)
                sheetRow.createCell(2).setCellValue(row.description.orEmpty())
                languages.forEachIndexed { languageIndex, language ->
                    sheetRow
                        .createCell(FIRST_LANGUAGE_COLUMN + languageIndex)
                        .setCellValue(row.values[language].orEmpty())
                }
            }

            return ByteArrayOutputStream().use { out ->
                workbook.write(out)
                workbook.close()
                out.toByteArray()
            }
        }
    }

    fun read(
        input: InputStream,
        languages: List<String>,
    ): List<ImportedRowCommand> {
        val formatter = DataFormatter()
        return open(input).use { workbook ->
            if (workbook.numberOfSheets == 0) {
                throw ApiException(TranslationError.IMPORT_MALFORMED)
            }
            val sheet = workbook.getSheetAt(0)
            requireHeaders(row = sheet.getRow(0), formatter = formatter, expected = headersFor(languages))
            (1..sheet.lastRowNum)
                .asSequence()
                .mapNotNull { sheet.getRow(it) }
                .map { it.toCommand(formatter, languages) }
                .filter { row -> row.key.isNotEmpty() || row.values.values.any { it.isNotEmpty() } }
                .toList()
        }
    }

    private fun open(input: InputStream): Workbook =
        try {
            WorkbookFactory.create(input)
        } catch (e: IOException) {
            throw ApiException(TranslationError.IMPORT_MALFORMED, cause = e)
        } catch (e: IllegalArgumentException) {
            throw ApiException(TranslationError.IMPORT_MALFORMED, cause = e)
        } catch (e: POIXMLException) {
            throw ApiException(TranslationError.IMPORT_MALFORMED, cause = e)
        }

    private fun requireHeaders(
        row: Row?,
        formatter: DataFormatter,
        expected: List<String>,
    ) {
        if (row == null || expected.indices.map { row.textAt(it, formatter) } != expected) {
            throw ApiException(TranslationError.IMPORT_WRONG_COLUMNS, mapOf("expected" to expected.joinToString(", ")))
        }
    }

    private fun Row.toCommand(
        formatter: DataFormatter,
        languages: List<String>,
    ) = ImportedRowCommand(
        number = rowNum + 1,
        key = textAt(KEY_COLUMN, formatter),
        values = languages.withIndex().associate { (index, language) -> language to textAt(FIRST_LANGUAGE_COLUMN + index, formatter) },
    )

    private fun Row.textAt(
        index: Int,
        formatter: DataFormatter,
    ): String = getCell(index)?.let { formatter.formatCellValue(it).trim() }.orEmpty()

    // Fixed names, whatever the language of the reader: an import finds the columns by them.
    private fun headersFor(languages: List<String>) = listOf("key", "service", "description") + languages

    companion object {
        const val CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        private const val SHEET_NAME = "translations"
        private const val KEY_COLUMN = 0
        private const val FIRST_LANGUAGE_COLUMN = 3
        private const val ROW_WINDOW = 200
    }
}
