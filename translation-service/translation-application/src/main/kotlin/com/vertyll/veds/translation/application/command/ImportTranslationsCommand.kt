package com.vertyll.veds.translation.application.command

import java.util.UUID

data class ImportTranslationsCommand(
    val rows: List<ImportedRowCommand>,
    val importedBy: UUID,
)
