package com.vertyll.veds.shared.web.paging

/**
 * Whether a client asks how many entries a list has in all. Counting them reads the whole list, so it is done for who
 * says `Prefer: return=total-count` (RFC 7240).
 */
object TotalCount {
    /** The header that asks. */
    const val PREFER: String = "Prefer"

    /** The header that says the preference was honored. */
    const val PREFERENCE_APPLIED: String = "Preference-Applied"

    /** What a client prefers when it asks for the total. */
    const val PREFERENCE: String = "return=total-count"
    private val SPACES_AND_QUOTES = Regex("[\\s\"]")

    /** Whether [preferences], the value of the header, ask for the total. A preference may have parameters after `;`. */
    fun isAskedForBy(preferences: String?): Boolean =
        preferences.orEmpty().split(',').any {
            it.substringBefore(';').replace(regex = SPACES_AND_QUOTES, replacement = "").equals(PREFERENCE, ignoreCase = true)
        }
}
