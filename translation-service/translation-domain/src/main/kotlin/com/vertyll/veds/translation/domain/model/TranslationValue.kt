@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.translation.domain.model

import java.time.Instant
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

data class TranslationValue(
    val id: UUID = Uuid.generateV7().toJavaUuid(),
    val key: String,
    val language: LanguageTag,
    val defaultValue: String? = null,
    val overrideValue: String? = null,
    /** The default the override was written against; none when there was none, or when nothing is overridden. */
    val overriddenDefault: String? = null,
    val updatedBy: UUID? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val version: Long? = null,
) {
    val effectiveValue: String?
        get() = overrideValue ?: defaultValue

    val isOverridden: Boolean
        get() = overrideValue != null

    /** Whether the service ships another default than the one the override was written against. */
    val isOutdated: Boolean
        get() = isOverridden && overriddenDefault != defaultValue

    /** An override stays, against the default it was written for, unless the new default says the same. */
    fun withSeededDefault(value: String): TranslationValue =
        when (value) {
            defaultValue -> this
            overrideValue -> copy(defaultValue = value).withoutOverride()
            else -> copy(defaultValue = value, updatedAt = Instant.now())
        }

    /** Without the administrator's wording, which a key declared locked since then no longer has. */
    fun withoutOverride(): TranslationValue =
        if (overrideValue == null) this else copy(overrideValue = null, overriddenDefault = null, updatedAt = Instant.now())

    /** The same wording again is one written against the present default, and the default itself is no override. */
    fun overriddenBy(
        editor: UUID,
        value: String,
    ): TranslationValue {
        require(value.isNotBlank()) { "translation value must not be blank" }
        if (value == defaultValue) return overrideCleared(editor)
        return copy(overrideValue = value, overriddenDefault = defaultValue, updatedBy = editor, updatedAt = Instant.now())
    }

    fun overrideCleared(editor: UUID): TranslationValue =
        copy(overrideValue = null, overriddenDefault = null, updatedBy = editor, updatedAt = Instant.now())

    companion object {
        fun seeded(
            key: String,
            language: LanguageTag,
            value: String,
        ): TranslationValue = TranslationValue(key = key, language = language, defaultValue = value)
    }
}
