@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.translation.application.service.command

import com.vertyll.veds.sharederror.ApiException
import com.vertyll.veds.translation.application.ENGLISH
import com.vertyll.veds.translation.application.InMemoryKeyRepository
import com.vertyll.veds.translation.application.InMemoryLanguageRepository
import com.vertyll.veds.translation.application.InMemoryValueRepository
import com.vertyll.veds.translation.application.POLISH
import com.vertyll.veds.translation.application.PROJECT_MANAGEMENT_SERVICE
import com.vertyll.veds.translation.application.PROJECT_NOT_FOUND_KEY
import com.vertyll.veds.translation.application.SilentLogger
import com.vertyll.veds.translation.application.command.CatalogueEntryCommand
import com.vertyll.veds.translation.application.command.ClearOverrideCommand
import com.vertyll.veds.translation.application.command.ImportTranslationsCommand
import com.vertyll.veds.translation.application.command.ImportedRowCommand
import com.vertyll.veds.translation.application.command.OverrideTranslationCommand
import com.vertyll.veds.translation.application.command.RegisterCatalogueCommand
import com.vertyll.veds.translation.application.dto.ImportResultResponse
import com.vertyll.veds.translation.application.dto.RejectedTranslationResponse
import com.vertyll.veds.translation.domain.error.TranslationError
import com.vertyll.veds.translation.domain.model.Language
import com.vertyll.veds.translation.domain.model.LanguageTag
import com.vertyll.veds.translation.domain.model.TranslationKey
import com.vertyll.veds.translation.domain.model.TranslationValue
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class TranslationCommandServiceTest {
    private val keys = InMemoryKeyRepository()
    private val values = InMemoryValueRepository()
    private val languages = InMemoryLanguageRepository()

    private val service = TranslationCommandService(keys, values, languages, SilentLogger)

    private val editor = Uuid.generateV7().toJavaUuid()

    init {
        languages.given(
            Language(tag = ENGLISH, displayName = "English", isDefault = true),
            Language(tag = POLISH, displayName = "Polski"),
        )
    }

    private fun entry(
        key: String = PROJECT_NOT_FOUND_KEY,
        description: String? = null,
        defaults: Map<String, String> = mapOf("en" to "Project not found"),
        locked: Boolean = false,
    ) = CatalogueEntryCommand(key = key, description = description, defaultValues = defaults, locked = locked)

    private fun register(
        sourceService: String = PROJECT_MANAGEMENT_SERVICE,
        vararg entries: CatalogueEntryCommand,
    ) = service.registerCatalogue(RegisterCatalogueCommand(sourceService, entries.toList()))

    @Test
    fun `a service's keys are registered under its own name`() {
        register(entries = arrayOf(entry()))

        val key = keys.findByKey(PROJECT_NOT_FOUND_KEY)!!
        assertEquals(PROJECT_MANAGEMENT_SERVICE, key.sourceService)
    }

    @Test
    fun `defaults are seeded for every language they are given in`() {
        assertEquals(2, register(entries = arrayOf(entry(defaults = mapOf("en" to NOT_FOUND, "pl" to NIE_ZNALEZIONO)))))

        assertEquals(NOT_FOUND, values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.defaultValue)
        assertEquals(NIE_ZNALEZIONO, values.find(PROJECT_NOT_FOUND_KEY, POLISH)!!.defaultValue)
    }

    @Test
    fun `re-registering an unchanged catalogue writes nothing`() {
        register(entries = arrayOf(entry()))

        assertEquals(0, register(entries = arrayOf(entry())))
    }

    @Test
    fun `a changed default is written on the next registration`() {
        register(entries = arrayOf(entry(defaults = mapOf("en" to NOT_FOUND))))

        assertEquals(1, register(entries = arrayOf(entry(defaults = mapOf("en" to NO_SUCH_PROJECT)))))
        assertEquals(NO_SUCH_PROJECT, values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.defaultValue)
    }

    @Test
    fun `re-registering does not undo an administrator's correction`() {
        register(entries = arrayOf(entry(defaults = mapOf("en" to NOT_FOUND))))
        service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", "We could not find that project"), editor, null)

        register(entries = arrayOf(entry(defaults = mapOf("en" to "Project missing"))))

        val stored = values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!
        assertEquals("We could not find that project", stored.effectiveValue)
        assertEquals("Project missing", stored.defaultValue)
    }

    @Test
    fun `another service cannot take over a key`() {
        register(sourceService = PROJECT_MANAGEMENT_SERVICE, entries = arrayOf(entry()))

        val error = assertFailsWith<ApiException> { register(sourceService = "file-service", entries = arrayOf(entry())) }

        assertEquals(TranslationError.KEY_OWNED_BY_ANOTHER_SERVICE, error.error)
        assertEquals(PROJECT_MANAGEMENT_SERVICE, keys.findByKey(PROJECT_NOT_FOUND_KEY)!!.sourceService)
    }

    @Test
    fun `the owning service may update its own description`() {
        register(entries = arrayOf(entry(description = "Old")))

        register(entries = arrayOf(entry(description = "Shown when a project id does not resolve")))

        assertEquals("Shown when a project id does not resolve", keys.findByKey(PROJECT_NOT_FOUND_KEY)!!.description)
    }

    @Test
    fun `a default for a language this deployment does not serve is skipped`() {
        assertEquals(1, register(entries = arrayOf(entry(defaults = mapOf("en" to NOT_FOUND, "de" to "Nicht gefunden")))))

        assertNull(
            values.find(
                PROJECT_NOT_FOUND_KEY,
                LanguageTag("de"),
            ),
        )
    }

    private fun givenKey(key: String = PROJECT_NOT_FOUND_KEY) =
        TranslationKey(key = key, sourceService = PROJECT_MANAGEMENT_SERVICE).also { keys.given(it) }

    @Test
    fun `a key registered without a text, or with a blank one, is refused and nothing is stored`() {
        listOf(emptyMap(), mapOf("en" to " "), mapOf("pl" to "Tak", "en" to "")).forEach { texts ->
            val catalogue =
                RegisterCatalogueCommand(
                    sourceService = PROJECT_MANAGEMENT_SERVICE,
                    entries = listOf(CatalogueEntryCommand(key = PROJECT_NOT_FOUND_KEY, description = null, defaultValues = texts)),
                )

            val error = assertFailsWith<ApiException> { service.registerCatalogue(catalogue) }

            assertEquals(TranslationError.VALUE_REQUIRED, error.error)
        }
        assertTrue(values.stored.isEmpty())
    }

    @Test
    fun `a locked text is neither reworded nor restored`() {
        register(entries = arrayOf(entry(locked = true)))

        val refusals =
            listOf(
                assertFailsWith<ApiException> {
                    service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", NO_SUCH_PROJECT), editor, null)
                },
                assertFailsWith<ApiException> {
                    service.clearOverride(ClearOverrideCommand(PROJECT_NOT_FOUND_KEY, "en"), editor)
                },
            )

        assertEquals(List(refusals.size) { TranslationError.KEY_LOCKED }, refusals.map { it.error })
        assertEquals("Project not found", values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.effectiveValue)
    }

    @Test
    fun `a text locked later loses the wording it was given before`() {
        register(entries = arrayOf(entry()))
        service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", NO_SUCH_PROJECT), editor, null)

        register(entries = arrayOf(entry(locked = true)))

        assertEquals("Project not found", values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.effectiveValue)
    }

    @Test
    fun `an override becomes the value users see and records who wrote it`() {
        givenKey()
        values.given(TranslationValue.seeded(PROJECT_NOT_FOUND_KEY, ENGLISH, NOT_FOUND))

        service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", "We could not find that"), editor, null)

        val stored = values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!
        assertEquals("We could not find that", stored.effectiveValue)
        assertEquals(editor, stored.updatedBy)
        assertTrue(stored.isOverridden)
    }

    @Test
    fun `a key no service has declared cannot be overridden`() {
        val error =
            assertFailsWith<ApiException> { service.override(OverrideTranslationCommand(MADE_UP_KEY, "en", "Hello"), editor, null) }

        assertEquals(TranslationError.KEY_NOT_FOUND, error.error)
    }

    @Test
    fun `a language this deployment does not serve cannot be overridden`() {
        givenKey()

        val error =
            assertFailsWith<ApiException> {
                service.override(
                    OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "de", "Hallo"),
                    editor,
                    null,
                )
            }

        assertEquals(TranslationError.LANGUAGE_NOT_FOUND, error.error)
    }

    @Test
    fun `a language written as no language tag cannot be overridden`() {
        givenKey()

        val error =
            assertFailsWith<ApiException> {
                service.override(
                    OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "not a language", "Hallo"),
                    editor,
                    null,
                )
            }

        assertEquals(TranslationError.LANGUAGE_NOT_FOUND, error.error)
    }

    @Test
    fun `a malformed ICU pattern is rejected where it is typed`() {
        givenKey()

        val error =
            assertFailsWith<ApiException> {
                service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", "Hello {name"), editor, null)
            }

        assertEquals(TranslationError.INVALID_ICU_PATTERN, error.error)
        assertNull(values.find(PROJECT_NOT_FOUND_KEY, ENGLISH))
    }

    @Test
    fun `an override against a stale version is refused`() {
        givenKey()
        values.given(TranslationValue(key = PROJECT_NOT_FOUND_KEY, language = ENGLISH, version = 3L))

        val error =
            assertFailsWith<ApiException> {
                service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", "New"), editor, version = 1L)
            }

        assertEquals(TranslationError.VERSION_MISMATCH, error.error)
    }

    @Test
    fun `clearing an override restores the shipped default`() {
        givenKey()
        values.given(
            TranslationValue.seeded(PROJECT_NOT_FOUND_KEY, ENGLISH, NOT_FOUND).overriddenBy(editor, "Custom"),
        )

        service.clearOverride(ClearOverrideCommand(PROJECT_NOT_FOUND_KEY, "en"), editor)

        val stored = values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!
        assertEquals(NOT_FOUND, stored.effectiveValue)
        assertTrue(!stored.isOverridden)
    }

    @Test
    fun `clearing a value that was never written is refused`() {
        givenKey()

        val error = assertFailsWith<ApiException> { service.clearOverride(ClearOverrideCommand(PROJECT_NOT_FOUND_KEY, "en"), editor) }

        assertEquals(TranslationError.VALUE_NOT_FOUND, error.error)
    }

    private fun row(
        number: Int,
        key: String,
        en: String = "",
        pl: String = "",
    ) = ImportedRowCommand(number = number, key = key, values = mapOf("en" to en, "pl" to pl))

    private fun import(vararg rows: ImportedRowCommand) =
        service.import(ImportTranslationsCommand(rows = rows.toList(), importedBy = editor))

    private fun rejectionsOf(vararg rows: ImportedRowCommand): List<RejectedTranslationResponse> {
        val refused = assertFailsWith<ApiException> { import(*rows) }
        assertEquals(TranslationError.IMPORT_REJECTED, refused.error)
        return (refused.params.getValue("rejections") as List<*>)
            .map { assertIs<RejectedTranslationResponse>(it) }
            .also { assertEquals(it.size, refused.params["count"]) }
    }

    @Test
    fun `an imported text that differs becomes an override, and only that one`() {
        register(entries = arrayOf(entry(defaults = mapOf("en" to NOT_FOUND, "pl" to NIE_ZNALEZIONO))))

        val result = import(row(2, PROJECT_NOT_FOUND_KEY, en = IMPORTED_WORDING, pl = NIE_ZNALEZIONO))

        assertEquals(ImportResultResponse(updated = 1, unchanged = 0), result)
        assertEquals(IMPORTED_WORDING, values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.effectiveValue)
        assertFalse(values.find(PROJECT_NOT_FOUND_KEY, POLISH)!!.isOverridden)
    }

    @Test
    fun `a file imported as it was exported changes nothing, a missing translation and a locked text included`() {
        register(entries = arrayOf(entry(), entry(key = LOCKED_KEY, locked = true)))

        val result = import(row(2, PROJECT_NOT_FOUND_KEY, en = "Project not found"), row(3, LOCKED_KEY, en = "Project not found"))

        assertEquals(ImportResultResponse(updated = 0, unchanged = 2), result)
        assertTrue(values.stored.values.none { it.isOverridden })
    }

    @Test
    fun `importing the shipped default takes the override away`() {
        register(entries = arrayOf(entry()))
        service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", NO_SUCH_PROJECT), editor, null)

        import(row(2, PROJECT_NOT_FOUND_KEY, en = "Project not found"))

        assertFalse(values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.isOverridden)
    }

    @Test
    fun `one error keeps the whole file out, and every error is listed with its row, key and language`() {
        register(
            entries =
                arrayOf(
                    entry(defaults = mapOf("en" to NOT_FOUND, "pl" to NIE_ZNALEZIONO)),
                    entry(key = COUNT_KEY, defaults = mapOf("en" to TASKS_LEFT_PATTERN)),
                    entry(key = LOCKED_KEY, locked = true),
                ),
        )

        val rejections =
            rejectionsOf(
                row(2, PROJECT_NOT_FOUND_KEY, en = "Hello {name", pl = ""),
                row(3, COUNT_KEY, en = "{liczba} tasks left"),
                row(4, LOCKED_KEY, en = NO_SUCH_PROJECT),
                row(5, MADE_UP_KEY, en = "Orphan"),
                row(6, PROJECT_NOT_FOUND_KEY, en = IMPORTED_WORDING, pl = NIE_ZNALEZIONO),
            )

        assertEquals(
            listOf(
                listOf(2, PROJECT_NOT_FOUND_KEY, "en", TranslationError.INVALID_ICU_PATTERN.key),
                listOf(2, PROJECT_NOT_FOUND_KEY, "pl", TranslationError.VALUE_REQUIRED.key),
                listOf(3, COUNT_KEY, "en", TranslationError.UNKNOWN_ARGUMENTS.key),
                listOf(4, LOCKED_KEY, "en", TranslationError.KEY_LOCKED.key),
                listOf(5, MADE_UP_KEY, null, TranslationError.KEY_NOT_FOUND.key),
                listOf(6, PROJECT_NOT_FOUND_KEY, null, TranslationError.IMPORT_DUPLICATE_KEY.key),
            ),
            rejections.map { listOf(it.row, it.key, it.language, it.code) },
        )
        assertTrue(values.stored.values.none { it.isOverridden })
    }

    @Test
    fun `an override keeping the default's arguments is accepted`() {
        register(entries = arrayOf(entry(defaults = mapOf("en" to TASKS_LEFT_PATTERN))))

        service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", "Tasks remaining: {count}"), editor, null)

        assertEquals("Tasks remaining: {count}", values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.effectiveValue)
    }

    @Test
    fun `an override that renames an argument is refused`() {
        register(entries = arrayOf(entry(defaults = mapOf("en" to TASKS_LEFT_PATTERN))))

        val error =
            assertFailsWith<ApiException> {
                service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", "{liczba} tasks left"), editor, null)
            }

        assertEquals(TranslationError.UNKNOWN_ARGUMENTS, error.error)
        assertEquals(TASKS_LEFT_PATTERN, values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.effectiveValue)
    }

    @Test
    fun `an override may leave an argument out`() {
        register(entries = arrayOf(entry(defaults = mapOf("en" to "{name} has {count} tasks"))))

        service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "en", "{name} is busy"), editor, null)

        assertEquals("{name} is busy", values.find(PROJECT_NOT_FOUND_KEY, ENGLISH)!!.effectiveValue)
    }

    @Test
    fun `a language with no shipped default is checked by the arguments of the others`() {
        register(entries = arrayOf(entry(defaults = mapOf("en" to TASKS_LEFT_PATTERN))))

        val error =
            assertFailsWith<ApiException> {
                service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "pl", "Zostało {liczba}"), editor, null)
            }
        assertEquals(TranslationError.UNKNOWN_ARGUMENTS, error.error)

        service.override(OverrideTranslationCommand(PROJECT_NOT_FOUND_KEY, "pl", "Zostało {count}"), editor, null)
        assertEquals("Zostało {count}", values.find(PROJECT_NOT_FOUND_KEY, POLISH)!!.effectiveValue)
    }

    @Test
    fun `an import fills in a language with no shipped default, and takes the text away again`() {
        register(entries = arrayOf(entry(defaults = mapOf("en" to TASKS_LEFT_PATTERN))))

        import(row(2, PROJECT_NOT_FOUND_KEY, en = TASKS_LEFT_PATTERN, pl = "Zostało {count}"))
        assertEquals("Zostało {count}", values.find(PROJECT_NOT_FOUND_KEY, POLISH)!!.effectiveValue)

        import(row(2, PROJECT_NOT_FOUND_KEY, en = TASKS_LEFT_PATTERN))
        assertNull(values.find(PROJECT_NOT_FOUND_KEY, POLISH)!!.effectiveValue)
    }
}

private const val NOT_FOUND = "Not found"
private const val NIE_ZNALEZIONO = "Nie znaleziono"
private const val NO_SUCH_PROJECT = "No such project"
private const val TASKS_LEFT_PATTERN = "{count} tasks left"
private const val COUNT_KEY = "task.count"
private const val LOCKED_KEY = "legal.terms"
private const val MADE_UP_KEY = "made.up_key"
private const val IMPORTED_WORDING = "Imported wording"
