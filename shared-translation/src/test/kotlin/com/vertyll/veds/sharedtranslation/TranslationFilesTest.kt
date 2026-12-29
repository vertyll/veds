package com.vertyll.veds.sharedtranslation

import org.junit.jupiter.api.Test
import tools.jackson.core.exc.StreamReadException
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TranslationFilesTest {
    @Test
    fun `carries the keys of every file and their languages`() {
        val catalogue = translationCatalogue(sourceService = "sample-service", folder = "sample") { it.startsWith("sample.legal.") }

        assertEquals("sample-service", catalogue.sourceService)
        assertEquals(
            listOf(
                TranslationKeyDefinition(key = "sample.englishOnly", defaultValues = mapOf("en" to "Only here.")),
                TranslationKeyDefinition(
                    key = "sample.legal.terms",
                    defaultValues = mapOf("pl" to "Regulamin", "en" to "Terms"),
                    locked = true,
                ),
            ),
            catalogue.definitions,
        )
    }

    /**
     * Two places believing they own the same message would make the winner depend on declaration
     * order, so the clash has to fail at start-up rather than resolve silently.
     */
    @Test
    fun `refuses a key written twice in one file`() {
        val failure = assertFailsWith<StreamReadException> { translationCatalogue(sourceService = "sample-service", folder = "duplicated") }

        assertContains(failure.message.orEmpty(), "sample.saved")
    }

    /**
     * A pattern that cannot compile is caught where it is written, not when a user first hits the
     * branch that renders it.
     */
    @Test
    fun `refuses a malformed pattern`() {
        val failure =
            assertFailsWith<IllegalArgumentException> { translationCatalogue(sourceService = "sample-service", folder = "malformed") }

        assertContains(failure.message.orEmpty(), "sample.count")
    }

    @Test
    fun `refuses a folder that lacks a language`() {
        val failure =
            assertFailsWith<IllegalArgumentException> { translationCatalogue(sourceService = "sample-service", folder = "missing") }

        assertContains(failure.message.orEmpty(), "i18n/missing/pl.json")
    }
}
