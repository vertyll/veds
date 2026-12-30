package com.vertyll.veds.translation.infrastructure.web

import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.translation.application.command.CatalogueEntryCommand
import com.vertyll.veds.translation.application.command.OverrideTranslationCommand
import com.vertyll.veds.translation.application.command.RegisterCatalogueCommand
import com.vertyll.veds.translation.application.port.inbound.command.TranslationCommandUseCase
import com.vertyll.veds.translation.application.port.inbound.query.TranslationQueryUseCase
import com.vertyll.veds.translation.domain.model.TranslationStatus
import com.vertyll.veds.translation.infrastructure.IntegrationTestBase
import org.junit.jupiter.api.Test
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@AutoConfigureMockMvc
internal class TranslationCatalogueIntegrationTest(
    private val mockMvc: MockMvc,
    private val commands: TranslationCommandUseCase,
    private val queries: TranslationQueryUseCase,
) : IntegrationTestBase() {
    @Test
    fun `the languages are seeded at start-up, Polish the default`() {
        mockMvc
            .perform(get("/translations/languages"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.items[?(@.tag == 'pl')].is_default").value(true))
            .andExpect(jsonPath("$.items[?(@.tag == 'en')].is_default").value(false))
    }

    @Test
    fun `the service's own catalogue is served at start-up in each language, with no token`() {
        mockMvc
            .perform(get("/translations/{language}", "pl"))
            .andExpect(status().isOk)
            .andExpect(header().exists(HttpHeaders.ETAG))
            .andExpect(jsonPath("$.language").value("pl"))
            .andExpect(jsonPath("$.entries['common.accessDenied']").value("Nie masz uprawnień do tej operacji."))
            .andExpect(jsonPath("$.entries['translation.import.malformed']").value("Nie udało się odczytać pliku."))

        mockMvc
            .perform(get("/translations/{language}", "en"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.entries['common.accessDenied']").value("You are not allowed to perform this action."))
    }

    @Test
    fun `the texts are sent again only once they have changed`() {
        val answer = mockMvc.perform(get("/translations/{language}", "en")).andReturn().response

        assertEquals("no-cache", answer.getHeader(HttpHeaders.CACHE_CONTROL))
        mockMvc
            .perform(get("/translations/{language}", "en").header(HttpHeaders.IF_NONE_MATCH, answer.getHeader(HttpHeaders.ETAG)!!))
            .andExpect(status().isNotModified)
    }

    @Test
    fun `the texts of the web interface are served with the rest, in each language`() {
        mockMvc
            .perform(get("/translations/{language}", "pl"))
            .andExpect(jsonPath("$.entries['interface.basic.save']").value("Zapisz"))

        mockMvc
            .perform(get("/translations/{language}", "en"))
            .andExpect(jsonPath("$.entries['interface.basic.save']").value("Save"))
    }

    @Test
    fun `a service registers its keys and they are served`() {
        val catalogue =
            """
            {
              "source_service": "sample-service",
              "entries": [
                {"key": "sample.greeting", "description": "A greeting", "default_values": {"pl": "Cześć", "en": "Hello"}}
              ]
            }
            """.trimIndent()

        mockMvc
            .perform(
                post("/internal/translations/catalogue").contentType(MediaType.APPLICATION_JSON).content(catalogue),
            ).andExpect(status().isOk)

        mockMvc
            .perform(get("/translations/{language}", "pl"))
            .andExpect(jsonPath("$.entries['sample.greeting']").value("Cześć"))
    }

    @Test
    fun `the keys in a status are found before they are split into pages`() {
        ship("lookup.followed" to mapOf("pl" to "Tak", "en" to "Yes"))
        ship("lookup.untranslated" to mapOf("en" to "New"))
        ship("lookup.worded" to mapOf("pl" to "Nie", "en" to "No"))
        ship("lookup.wordedBefore" to mapOf("pl" to "Usuń", "en" to "Delete"))
        listOf("lookup.worded", "lookup.wordedBefore").forEach { key ->
            commands.override(OverrideTranslationCommand(key, "pl", "Po swojemu"), EDITOR, null)
        }
        ship("lookup.wordedBefore" to mapOf("pl" to "Dezaktywuj", "en" to "Delete"))

        assertEquals(listOf("lookup.untranslated"), keysIn(TranslationStatus.MISSING))
        assertEquals(listOf("lookup.worded", "lookup.wordedBefore"), keysIn(TranslationStatus.OVERRIDDEN))
        assertEquals(listOf("lookup.wordedBefore"), keysIn(TranslationStatus.OUTDATED))

        val firstPage = queries.searchKeys(LOOKUP, null, TranslationStatus.OVERRIDDEN, PageRequest(limit = 1, counted = true))
        assertEquals(2, firstPage.totalElements)
        assertEquals(listOf("lookup.worded"), firstPage.content.map { it.key })
        val secondPage =
            queries.searchKeys(LOOKUP, null, TranslationStatus.OVERRIDDEN, PageRequest(assertNotNull(firstPage.next), limit = 1))
        assertEquals(listOf("lookup.wordedBefore"), secondPage.content.map { it.key })
        assertEquals(4, queries.searchKeys(LOOKUP, null, null, PageRequest(limit = 10, counted = true)).totalElements)
    }

    private fun ship(entry: Pair<String, Map<String, String>>) =
        commands.registerCatalogue(
            RegisterCatalogueCommand(
                sourceService = "lookup-service",
                entries = listOf(CatalogueEntryCommand(key = entry.first, description = null, defaultValues = entry.second)),
            ),
        )

    private fun keysIn(status: TranslationStatus) = queries.searchKeys(LOOKUP, null, status, PageRequest(limit = 10)).content.map { it.key }

    @Test
    fun `the administration needs a token`() {
        mockMvc.perform(get("/admin/translations/keys")).andExpect(status().isUnauthorized)
    }

    private companion object {
        private const val LOOKUP = "lookup."
        private val EDITOR = UUID.randomUUID()
    }
}
