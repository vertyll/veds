package com.vertyll.veds.shared.web.error

/** The names of fields as the API writes them, which are those in the code in `snake_case`. */
internal object FieldNames {
    private val WORD_START = Regex("(?<=[a-z0-9])(?=[A-Z])")

    /** The name a client knows [path] by, such as `start_date` for `startDate`. */
    fun inApi(path: String): String = path.replace(WORD_START, "_").lowercase()
}
