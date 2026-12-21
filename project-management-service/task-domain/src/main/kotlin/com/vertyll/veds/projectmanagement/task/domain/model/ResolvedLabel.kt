package com.vertyll.veds.projectmanagement.task.domain.model

data class ResolvedLabel(
    val name: String,
    val language: String,
)

internal fun Map<String, String>.resolveLabel(language: LanguageTag): ResolvedLabel {
    this[language.value]?.let { return ResolvedLabel(name = it, language = language.value) }
    val entry = entries.minByOrNull { it.key } ?: error("label projection has no names at all")
    return ResolvedLabel(name = entry.value, language = entry.key)
}
