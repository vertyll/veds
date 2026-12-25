package com.vertyll.veds.projectmanagement.project.application.dto

import java.util.UUID

/**
 * Another object, named by its id alone. A request or a response points at one with an object rather than a field such as
 * `statusId`, so more can be said of it later without another field.
 */
data class ObjectReference(
    val id: UUID,
) {
    companion object {
        fun ofNullable(id: UUID?): ObjectReference? = id?.let(::ObjectReference)
    }
}
