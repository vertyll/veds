package com.vertyll.veds.shared.web.http

import com.vertyll.veds.shared.web.error.RejectedParameterException

/**
 * Reads `?sort=`: the fields to sort by, separated by commas, each with `-` before it to go
 * from the last to the first, such as `-created_at,name`.
 */
object SortQuery {
    private const val PARAMETER = "sort"

    /** A field to sort by. */
    data class SortedBy<F : Enum<F>>(
        /** The constant the parameter names in lower case. */
        val field: F,
        /** Whether the last comes first. */
        val descending: Boolean,
    )

    /**
     * The fields [sort] names among the constants of [F], none when it is absent.
     *
     * @throws RejectedParameterException when it names one that is not there, or one twice
     */
    inline fun <reified F : Enum<F>> parse(sort: String?): List<SortedBy<F>> =
        parse(sort, enumValues<F>().associateBy { it.name.lowercase() })

    /** What [parse] does, for the constants of an enumeration under the names a client gives them. */
    fun <F : Enum<F>> parse(
        sort: String?,
        fields: Map<String, F>,
    ): List<SortedBy<F>> {
        if (sort.isNullOrBlank()) return emptyList()

        val order =
            sort.split(',').map { part ->
                val name = part.trim()
                val field = fields[name.removePrefix("-").removePrefix("+")] ?: throw RejectedParameterException(PARAMETER)
                SortedBy(field, descending = name.startsWith("-"))
            }
        if (order.distinctBy { it.field }.size < order.size) throw RejectedParameterException(PARAMETER)
        return order
    }
}
