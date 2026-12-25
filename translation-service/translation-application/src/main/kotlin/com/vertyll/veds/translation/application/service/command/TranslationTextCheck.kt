package com.vertyll.veds.translation.application.service.command

import com.vertyll.veds.sharederror.ApiException
import com.vertyll.veds.sharedtranslation.IcuPatternValidator
import com.vertyll.veds.translation.domain.error.TranslationError
import com.vertyll.veds.translation.domain.model.LanguageTag
import com.vertyll.veds.translation.domain.model.TranslationValue

/** Decides whether a text may be stored, the same way whether it is registered, typed or imported. */
internal object TranslationTextCheck {
    /** Why [text] cannot replace the wording of [current], or `null` when it can. */
    fun refusalOf(
        current: TranslationValue,
        valuesOfKey: List<TranslationValue>,
        text: String,
    ): ApiException? =
        patternRefusalOf(key = current.key, tag = current.language, text = text)
            ?: unknownArguments(tag = current.language, valuesOfKey = valuesOfKey, newValue = text)
                ?.let { refusal(error = TranslationError.UNKNOWN_ARGUMENTS, key = current.key, tag = current.language, reason = it) }

    /** Why [text] is not a message anyone could render, or `null` when it is one. */
    fun patternRefusalOf(
        key: String,
        tag: LanguageTag,
        text: String,
    ): ApiException? =
        IcuPatternValidator
            .validate(language = tag.value, pattern = text)
            ?.let { refusal(error = TranslationError.INVALID_ICU_PATTERN, key = key, tag = tag, reason = it) }

    private fun refusal(
        error: TranslationError,
        key: String,
        tag: LanguageTag,
        reason: String,
    ) = ApiException(error, mapOf("key" to key, "language" to tag.value, "reason" to reason))

    private fun unknownArguments(
        tag: LanguageTag,
        valuesOfKey: List<TranslationValue>,
        newValue: String,
    ): String? {
        // Nobody fills in an argument no default uses, so a reader would see it as it is; one left out does no harm. The
        // code fills in the same ones whatever the language, so a text without a default is checked by those of the others.
        val known =
            valuesOfKey
                .flatMap { value ->
                    value.defaultValue
                        ?.let { IcuPatternValidator.argumentsOf(language = value.language.value, pattern = it) }
                        .orEmpty()
                }.toSet()
        val unknown = IcuPatternValidator.argumentsOf(language = tag.value, pattern = newValue) - known
        return unknown.takeIf { it.isNotEmpty() }?.sorted()?.joinToString(", ")
    }
}
