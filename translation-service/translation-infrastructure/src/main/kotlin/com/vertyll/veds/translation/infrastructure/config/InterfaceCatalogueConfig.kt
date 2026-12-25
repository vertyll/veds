package com.vertyll.veds.translation.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalogue
import com.vertyll.veds.sharedtranslation.translations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.io.ClassPathResource
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.readValue

private const val LEGAL_TEXTS = "interface.legal."

/**
 * The texts of the web interface: its labels, titles and hints, which belong to no service.
 *
 * They are kept as one file per language, `catalogue/interface/<language>.json`, rather than in the DSL, as there are
 * hundreds of them and only a reader of the interface needs them side by side.
 * The terms and the privacy policy are locked: their wording and their date change only together, in the code.
 */
@Configuration
internal class InterfaceCatalogueConfig {
    @Bean
    fun interfaceTranslationCatalogue(jsonMapper: JsonMapper): TranslationCatalogue {
        val texts = LanguageSeeder.LANGUAGES.associate { it.tag.value to jsonMapper.textsIn(it.tag.value) }
        val keys = texts.values.flatMap { it.keys }.toSortedSet()

        return translations("interface") {
            keys.forEach { key ->
                key(key, locked = key.startsWith(LEGAL_TEXTS)) {
                    texts.forEach { (language, entries) ->
                        language(
                            code = language,
                            value = requireNotNull(entries[key]) { "the interface text '$key' is missing in '$language'" },
                        )
                    }
                }
            }
        }
    }

    private fun JsonMapper.textsIn(language: String): Map<String, String> =
        ClassPathResource("catalogue/interface/$language.json").inputStream.use { readValue(it) }
}
