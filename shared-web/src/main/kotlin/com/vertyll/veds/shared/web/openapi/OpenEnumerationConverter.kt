package com.vertyll.veds.shared.web.openapi

import io.swagger.v3.core.converter.AnnotatedType
import io.swagger.v3.core.converter.ModelConverter
import io.swagger.v3.core.converter.ModelConverterContext
import io.swagger.v3.oas.models.media.Schema
import tools.jackson.databind.type.TypeFactory

/**
 * Lists the values of an [open enumeration][OpenEnumerations] as `examples`, and says that there may be
 * more, in the words of the Zalando guidelines: `enum` would promise a client that the list is closed.
 */
internal class OpenEnumerationConverter(
    private val declared: List<OpenEnumerations>,
) : ModelConverter {
    override fun resolve(
        type: AnnotatedType,
        context: ModelConverterContext,
        chain: Iterator<ModelConverter>,
    ): Schema<*>? {
        val schema = if (chain.hasNext()) chain.next().resolve(type, context, chain) else null
        if (schema?.enum != null && isOpen(type)) {
            openUp(schema)
        }
        return schema
    }

    private fun isOpen(type: AnnotatedType): Boolean {
        val described = TypeFactory.createDefaultInstance().constructType(type.type).rawClass
        return declared.any { described in it }
    }

    private fun <T : Any> openUp(schema: Schema<T>) {
        schema.examples = schema.enum
        schema.enum = null
        schema.description = listOfNotNull(MAY_GROW, schema.description).joinToString(" ")
    }

    private companion object {
        private const val MAY_GROW = "Extensible enum."
    }
}
