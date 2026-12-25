package com.vertyll.veds.translation.infrastructure.config

import org.junit.jupiter.api.Test
import tools.jackson.module.kotlin.jacksonMapperBuilder
import kotlin.test.assertEquals

internal class InterfaceCatalogueConfigTest {
    @Test
    fun `a text nobody may change is shipped in every language`() {
        val catalogue = InterfaceCatalogueConfig().interfaceTranslationCatalogue(jacksonMapperBuilder().build())

        val incomplete = catalogue.definitions.filter { it.locked && it.defaultValues.size < LanguageSeeder.LANGUAGES.size }.map { it.key }

        assertEquals(emptyList(), incomplete)
    }
}
