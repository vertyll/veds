package com.vertyll.veds.sharedtranslation

import tools.jackson.core.StreamReadFeature
import tools.jackson.core.json.JsonFactory
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.json.JsonMapper

/** The languages every catalogue ships a file for. */
val SHIPPED_LANGUAGES: List<String> = listOf("pl", "en")

private val TEXTS = object : TypeReference<Map<String, String>>() {}

// Refuses a key written twice in a file, of which the second would silently win.
private val MAPPER =
    JsonMapper
        .builder(JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
        .build()

/**
 * Reads the translation keys owned by one service from its files, one per language:
 * `i18n/<folder>/<language>.json`, an object of keys and ICU patterns.
 *
 * A key may be in one file only: the other language then lacks its text until an administrator fills it in.
 * The folder keeps the catalogues of modules that share a classpath apart.
 *
 * Patterns are validated as they are read, so a malformed ICU pattern fails
 * at start-up in the service that owns it rather than at render time on
 * somebody's screen.
 *
 * @param sourceService identifies the owner; registration refuses a key another
 *        service already declared.
 * @param folder the folder under `i18n` the files are in.
 * @param isLocked whether nobody may reword the text of a key, not even an administrator.
 * @throws IllegalArgumentException on a missing file, a blank text or an invalid pattern.
 */
fun translationCatalogue(
    sourceService: String,
    folder: String,
    isLocked: (key: String) -> Boolean = { false },
): TranslationCatalogue {
    val texts = SHIPPED_LANGUAGES.associateWith { textsIn("i18n/$folder/$it.json") }
    val keys = texts.values.flatMapTo(sortedSetOf()) { it.keys }

    return TranslationCatalogue(
        sourceService = sourceService,
        definitions =
            keys.map { key ->
                val values = texts.mapNotNull { (language, entries) -> entries[key]?.let { language to it } }.toMap()
                values.forEach { (language, pattern) -> IcuPatternValidator.requireValid(key, language, pattern) }
                TranslationKeyDefinition(key = key, defaultValues = values, locked = isLocked(key))
            },
    )
}

private fun textsIn(path: String): Map<String, String> {
    val file = requireNotNull(TranslationCatalogue::class.java.classLoader.getResourceAsStream(path)) { "no translations at $path" }
    return file.use { MAPPER.readValue(it, TEXTS) }
}
