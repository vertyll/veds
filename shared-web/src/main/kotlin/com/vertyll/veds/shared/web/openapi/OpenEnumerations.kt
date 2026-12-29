package com.vertyll.veds.shared.web.openapi

import kotlin.reflect.KClass

/**
 * The enumerations of a module's API that may gain a value without the API being broken by it, such as
 * the kinds of a notification. A client has a default for a value it does not know. Every other
 * enumeration is described as closed.
 *
 * @param types the enumerations that may grow.
 */
class OpenEnumerations(
    vararg types: KClass<out Enum<*>>,
) {
    private val types: Set<Class<*>> = types.mapTo(mutableSetOf()) { it.java }

    internal operator fun contains(type: Class<*>): Boolean = type in types
}
