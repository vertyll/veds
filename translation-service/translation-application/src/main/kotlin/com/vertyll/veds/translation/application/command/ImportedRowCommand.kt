package com.vertyll.veds.translation.application.command

/** One row of an imported spreadsheet, with its texts by language; a text left out is empty. */
data class ImportedRowCommand(
    val number: Int,
    val key: String,
    val values: Map<String, String>,
)
