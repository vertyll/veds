package com.vertyll.veds.sharedtranslation

/**
 * Publishes a service's declared keys to the catalog.
 *
 * Implementations must be additive: insert what is new, refresh
 * `default_value`, and never touch `override_value`. Anything else would make
 * every deploy silently revert the administrators' work.
 */
fun interface TranslationCatalogRegistrar {
    /** Sends [catalog] to translation-service. */
    fun register(catalog: TranslationCatalog)
}
