package com.vertyll.veds.shared.web.error

import tools.jackson.core.JacksonException

/** The names of fields as the API writes them, which are those in the code in `snake_case`. */
internal object FieldNames {
    private val WORD_START = Regex("(?<=[a-z0-9])(?=[A-Z])")

    /** The name a client knows [path] by, such as `start_date` for `startDate`. */
    fun inApi(path: String): String = path.replace(WORD_START, "_").lowercase()

    /** The name of the field [path] leads to in a JSON body, such as `items[0].status`; none for the body itself. */
    fun ofPath(path: List<JacksonException.Reference>): String? =
        path
            .joinToString("") { step -> step.propertyName?.let { ".${inApi(it)}" } ?: "[${step.index}]" }
            .removePrefix(".")
            .ifEmpty { null }
}
