package com.vertyll.veds.translation.infrastructure.config

import com.vertyll.veds.sharedtranslation.SHIPPED_LANGUAGES
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class InterfaceCatalogConfigTest {
    @Test
    fun `a text nobody may change is shipped in every language`() {
        val catalog = InterfaceCatalogConfig().interfaceTranslationCatalog()

        val incomplete = catalog.definitions.filter { it.locked && it.defaultValues.size < LanguageSeeder.LANGUAGES.size }.map { it.key }

        assertEquals(emptyList(), incomplete)
    }

    @Test
    fun `the application offers the languages the catalogs ship`() {
        assertEquals(SHIPPED_LANGUAGES, LanguageSeeder.LANGUAGES.map { it.tag.value })
    }
}
