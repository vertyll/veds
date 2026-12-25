package com.vertyll.veds.translation.application.service.command

import com.vertyll.veds.sharederror.ApiException
import com.vertyll.veds.translation.application.command.CatalogueEntryCommand
import com.vertyll.veds.translation.application.command.ClearOverrideCommand
import com.vertyll.veds.translation.application.command.ImportTranslationsCommand
import com.vertyll.veds.translation.application.command.ImportedRowCommand
import com.vertyll.veds.translation.application.command.OverrideTranslationCommand
import com.vertyll.veds.translation.application.command.RegisterCatalogueCommand
import com.vertyll.veds.translation.application.dto.ImportResultResponse
import com.vertyll.veds.translation.application.dto.TranslationValueResponse
import com.vertyll.veds.translation.application.mapper.TranslationValueMapper
import com.vertyll.veds.translation.application.port.inbound.command.TranslationCommandUseCase
import com.vertyll.veds.translation.application.port.outbound.UseCaseLogger
import com.vertyll.veds.translation.domain.error.TranslationError
import com.vertyll.veds.translation.domain.model.LanguageTag
import com.vertyll.veds.translation.domain.model.TranslationKey
import com.vertyll.veds.translation.domain.model.TranslationValue
import com.vertyll.veds.translation.domain.model.VersionGuard
import com.vertyll.veds.translation.domain.repository.LanguageRepository
import com.vertyll.veds.translation.domain.repository.TranslationKeyRepository
import com.vertyll.veds.translation.domain.repository.TranslationValueRepository
import java.util.UUID

private const val LANGUAGE_PARAM = "language"

class TranslationCommandService(
    private val keyRepository: TranslationKeyRepository,
    private val valueRepository: TranslationValueRepository,
    private val languageRepository: LanguageRepository,
    private val logger: UseCaseLogger,
) : TranslationCommandUseCase {
    override fun registerCatalogue(command: RegisterCatalogueCommand): Int {
        val known = languageRepository.findAll().map { it.tag }.toSet()
        var applied = 0

        requireTexts(command.entries)
        requireValidPatterns(command.entries)
        command.entries.forEach { entry ->
            keyRepository.save(keyDeclaredBy(entry = entry, sourceService = command.sourceService))

            entry.defaultValues.forEach { (rawTag, value) ->
                val tag = LanguageTag.of(rawTag)
                if (tag !in known) {
                    logger.warn("Ignoring default for unknown language {} on key {}", tag, entry.key)
                    return@forEach
                }

                val current = valueRepository.find(entry.key, tag)
                val updated =
                    current?.withSeededDefault(value)?.let { if (entry.locked) it.withoutOverride() else it }
                        ?: TranslationValue.seeded(entry.key, tag, value)

                if (current !== updated) {
                    valueRepository.save(updated)
                    applied++
                }
            }
        }

        logger.info("Registered {} keys from {}, {} values written", command.entries.size, command.sourceService, applied)
        return applied
    }

    // A key nobody gave a text would show readers the key in every language.
    private fun requireTexts(entries: List<CatalogueEntryCommand>) =
        entries
            .firstOrNull { (_, _, texts) -> texts.isEmpty() || texts.values.any(String::isBlank) }
            ?.let { throw ApiException(TranslationError.VALUE_REQUIRED, mapOf("key" to it.key)) }

    // Checked before anything is stored: a service built with an older library would otherwise seed what no one may save.
    private fun requireValidPatterns(entries: List<CatalogueEntryCommand>) =
        entries.forEach { entry ->
            entry.defaultValues.forEach { (rawTag, value) ->
                TranslationTextCheck.patternRefusalOf(key = entry.key, tag = LanguageTag.of(rawTag), text = value)?.let { throw it }
            }
        }

    private fun keyDeclaredBy(
        entry: CatalogueEntryCommand,
        sourceService: String,
    ): TranslationKey {
        val existing =
            keyRepository.findByKey(entry.key)
                ?: return TranslationKey(
                    key = entry.key,
                    sourceService = sourceService,
                    description = entry.description,
                    locked = entry.locked,
                )
        if (existing.sourceService != sourceService) {
            throw ApiException(
                TranslationError.KEY_OWNED_BY_ANOTHER_SERVICE,
                mapOf("key" to entry.key, "owner" to existing.sourceService),
            )
        }
        return existing.redeclaredBy(
            service = sourceService,
            newDescription = entry.description,
            newLocked = entry.locked,
        )
    }

    override fun override(
        command: OverrideTranslationCommand,
        editor: UUID,
        version: Long?,
    ): TranslationValueResponse {
        val tag = requireKnownLanguage(command.language)
        requireUnlocked(requireExistingKey(command.key))

        val current =
            valueRepository.find(command.key, tag)
                ?: TranslationValue(key = command.key, language = tag)

        TranslationTextCheck
            .refusalOf(current = current, valuesOfKey = valueRepository.findAllForKeys(listOf(command.key)), text = command.value)
            ?.let { throw it }

        VersionGuard.requireMatch(currentVersion = current.version, expectedVersion = version) {
            ApiException(TranslationError.VERSION_MISMATCH)
        }

        val saved = valueRepository.save(current.overriddenBy(editor, command.value))
        return TranslationValueMapper.toResponse(saved)
    }

    override fun clearOverride(
        command: ClearOverrideCommand,
        editor: UUID,
    ): TranslationValueResponse {
        val tag = requireKnownLanguage(command.language)
        requireUnlocked(requireExistingKey(command.key))
        val current =
            valueRepository.find(command.key, tag)
                ?: throw ApiException(
                    TranslationError.VALUE_NOT_FOUND,
                    mapOf("key" to command.key, LANGUAGE_PARAM to command.language),
                )

        return TranslationValueMapper.toResponse(valueRepository.save(current.overrideCleared(editor)))
    }

    override fun import(command: ImportTranslationsCommand): ImportResultResponse {
        val catalogue = catalogueOf(command.rows)
        val rejections = TranslationImportCheck(catalogue).rejectionsOf(command.rows)
        if (rejections.isNotEmpty()) {
            logger.info("Import refused: {} errors", rejections.size)
            throw ApiException(
                TranslationError.IMPORT_REJECTED,
                mapOf("count" to rejections.size, "rejections" to rejections),
            )
        }

        val changes = command.rows.map { catalogue.changesIn(it) }.filter { it.isNotEmpty() }
        valueRepository.saveAll(
            changes.flatten().map { (current, text) ->
                if (text == current.defaultValue.orEmpty()) {
                    current.overrideCleared(command.importedBy)
                } else {
                    current.overriddenBy(command.importedBy, text)
                }
            },
        )
        val result = ImportResultResponse(updated = changes.size, unchanged = command.rows.size - changes.size)
        logger.info("Import updated {} keys, {} unchanged", result.updated, result.unchanged)
        return result
    }

    private fun catalogueOf(rows: List<ImportedRowCommand>): ImportedCatalogue {
        val named = rows.map { it.key }.toSet()
        return ImportedCatalogue(
            keys = keyRepository.findAll().filter { it.key in named }.associateBy { it.key },
            values = valueRepository.findAllForKeys(named).associateBy { it.key to it.language },
            languages = languageRepository.findAll().map { it.tag },
        )
    }

    private fun requireKnownLanguage(raw: String): LanguageTag {
        val tag =
            LanguageTag.parse(raw)
                ?: throw ApiException(TranslationError.LANGUAGE_NOT_FOUND, mapOf(LANGUAGE_PARAM to raw))
        languageRepository.findByTag(tag)
            ?: throw ApiException(TranslationError.LANGUAGE_NOT_FOUND, mapOf(LANGUAGE_PARAM to raw))
        return tag
    }

    private fun requireUnlocked(key: TranslationKey) {
        if (key.locked) {
            throw ApiException(TranslationError.KEY_LOCKED, mapOf("key" to key.key))
        }
    }

    private fun requireExistingKey(key: String): TranslationKey =
        keyRepository.findByKey(key)
            ?: throw ApiException(TranslationError.KEY_NOT_FOUND, mapOf("key" to key))
}
