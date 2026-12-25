package com.vertyll.veds.translation.application.service.query

import com.vertyll.veds.translation.application.ENGLISH
import com.vertyll.veds.translation.application.InMemoryKeyRepository
import com.vertyll.veds.translation.application.InMemoryLanguageRepository
import com.vertyll.veds.translation.application.InMemoryValueRepository
import com.vertyll.veds.translation.application.POLISH
import com.vertyll.veds.translation.application.dto.TranslationValueResponse
import com.vertyll.veds.translation.domain.model.Language
import com.vertyll.veds.translation.domain.model.TranslationKey
import com.vertyll.veds.translation.domain.model.TranslationValue
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class TranslationQueryServiceTest {
    private val keys = InMemoryKeyRepository()
    private val values = InMemoryValueRepository()

    private val languages =
        InMemoryLanguageRepository().apply {
            given(
                Language(tag = POLISH, displayName = "Polski", isDefault = true),
                Language(tag = ENGLISH, displayName = "English"),
            )
        }

    private val service = TranslationQueryService(keys, values, languages)

    @Test
    fun `a key is read in every language, empty where it has no text yet`() {
        keys.given(TranslationKey(key = KEY, sourceService = SERVICE))
        values.given(TranslationValue(key = KEY, language = ENGLISH, defaultValue = "Save"))

        val (english, polish) = service.keyDetails(KEY).translations

        assertEquals("en" to "Save", english.language to english.text)
        assertEquals("pl" to "", polish.language to polish.text)
        assertNull(polish.version)
    }

    @Test
    fun `the default an override was written against is told only once there is another`() {
        keys.given(TranslationKey(key = KEY, sourceService = SERVICE))
        val custom = TranslationValue(key = KEY, language = ENGLISH, defaultValue = "Save", overrideValue = "Keep")

        fun read(value: TranslationValue): TranslationValueResponse {
            values.given(value)
            return service.keyDetails(KEY).translations.first()
        }

        assertNull(read(custom.copy(overriddenDefault = "Save")).overriddenDefault)
        assertEquals("Store", read(custom.copy(overriddenDefault = "Store")).overriddenDefault)
        val filledIn = read(custom.copy(overriddenDefault = null))
        assertTrue(filledIn.customized)
        assertEquals("", filledIn.overriddenDefault)
    }

    private companion object {
        private const val KEY = "a.key"
        private const val SERVICE = "file-service"
    }
}
