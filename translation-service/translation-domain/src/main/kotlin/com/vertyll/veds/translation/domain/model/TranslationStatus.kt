package com.vertyll.veds.translation.domain.model

/** What an administrator looks for in the catalogue; a key is in a status when any of its languages is. */
enum class TranslationStatus {
    /** Without a text, so readers see the key. */
    MISSING,

    /** Worded differently from the default. */
    OVERRIDDEN,

    /** Worded differently from a default that has changed since. */
    OUTDATED,
}
