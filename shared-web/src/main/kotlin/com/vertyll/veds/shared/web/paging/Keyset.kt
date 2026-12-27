package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import jakarta.persistence.TypedQuery

/**
 * The order a JPQL query reads a list in, which a cursor points into. The last field has another value in every entry,
 * so the entries that are otherwise equal keep their place from page to page.
 */
class Keyset(
    private val fields: List<Field>,
) {
    /** A field to sort by. */
    data class Field(
        /** Its name in the cursor. */
        val name: String,
        /** What it is in the query; never null, since nothing comes before or after a null. */
        val expression: String,
        /** Whether the last comes first. */
        val descending: Boolean = false,
    )

    /** What a query that gives rows selects after its own columns, for [keysOf]. */
    val columns: String = fields.joinToString { it.expression }

    constructor(vararg fields: Field) : this(fields.asList())

    /** The order to read in from a place, the other way round when the page goes backward. */
    fun orderFrom(place: PageCursor): String =
        fields.joinToString { "${it.expression} ${if (it.descending == place.backward) "ASC" else "DESC"}" }

    /** The condition that leaves the entries on the page's side of a place, all of them at either end of the list. */
    fun isBeyond(place: PageCursor): String {
        if (place.keys.isEmpty()) return "1 = 1"

        return fields.indices.joinToString(separator = " OR ", prefix = "(", postfix = ")") { index ->
            val field = fields[index]
            val comparison = if (field.descending == place.backward) ">" else "<"
            val equalBefore = fields.take(index).map { "${it.expression} = :${parameter(it.name)}" }
            (equalBefore + "${field.expression} $comparison :${parameter(field.name)}")
                .joinToString(separator = " AND ", prefix = "(", postfix = ")")
        }
    }

    /** What a query with [isBeyond] and [orderFrom] in it finds from a place, in the order of the list. */
    fun <T> read(
        query: TypedQuery<T>,
        place: PageCursor,
        limit: Int,
    ): List<T> {
        place.keys.forEach { (name, value) -> query.setParameter(parameter(name), value) }
        val found = query.setMaxResults(limit).resultList
        return if (place.backward) found.asReversed() else found
    }

    /** The values of the fields in a row that ends with [columns]. */
    fun keysOf(row: Array<*>): Map<String, Any> =
        fields.withIndex().associate { (index, field) ->
            field.name to checkNotNull(row[row.size - fields.size + index]) { "${field.name} is null" }
        }

    private fun parameter(name: String) = "key_$name"
}
