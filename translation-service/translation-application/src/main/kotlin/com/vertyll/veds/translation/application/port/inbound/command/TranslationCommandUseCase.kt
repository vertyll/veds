package com.vertyll.veds.translation.application.port.inbound.command

import com.vertyll.veds.translation.application.command.ClearOverrideCommand
import com.vertyll.veds.translation.application.command.ImportTranslationsCommand
import com.vertyll.veds.translation.application.command.OverrideTranslationCommand
import com.vertyll.veds.translation.application.command.RegisterCatalogueCommand
import com.vertyll.veds.translation.application.dto.ImportResultResponse
import com.vertyll.veds.translation.application.dto.TranslationValueResponse
import java.util.UUID

interface TranslationCommandUseCase {
    fun registerCatalogue(command: RegisterCatalogueCommand): Int

    fun override(
        command: OverrideTranslationCommand,
        editor: UUID,
        version: Long? = null,
    ): TranslationValueResponse

    fun clearOverride(
        command: ClearOverrideCommand,
        editor: UUID,
    ): TranslationValueResponse

    /** Takes every text of the spreadsheet or, when anything in it is wrong, none and names all that is. */
    fun import(command: ImportTranslationsCommand): ImportResultResponse
}
