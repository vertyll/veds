package com.vertyll.veds.sharedtranslation

import com.ibm.icu.text.MessageFormat
import com.ibm.icu.text.MessagePattern
import com.ibm.icu.text.PluralRules
import com.ibm.icu.text.PluralRules.PluralType
import java.util.Locale

/**
 * Checks that a pattern is a compilable ICU message, and that its plurals have every form of the language.
 *
 * Run twice for the same reason: an unbalanced brace in
 * `{count, plural, one{…}` does not fail quietly — it throws when the message is
 * rendered, in the middle of a page nobody was editing. So patterns are checked
 * when a service declares them and again when an administrator saves one.
 */
object IcuPatternValidator {
    private val PLURAL_FORMS = listOf("zero", "one", "two", "few", "many", "other")

    /** Throws [IllegalArgumentException] when [pattern] of [key] in [language] is not a valid ICU pattern. */
    fun requireValid(
        key: String,
        language: String,
        pattern: String,
    ) {
        val failure = validate(language, pattern)
        require(failure == null) { "invalid ICU pattern for '$key' [$language]: $failure" }
    }

    /** Why [pattern] is not a valid ICU pattern in [language], or `null` when it is. */
    fun validate(
        language: String,
        pattern: String,
    ): String? =
        try {
            MessageFormat(pattern, Locale.forLanguageTag(language))
            requiredPluralForms(language = language, message = pattern)?.let { "a plural in $language must have the forms $it" }
        } catch (e: IllegalArgumentException) {
            // The message is the whole point: it is shown to whoever tried to save
            // the pattern, so it is returned rather than logged and discarded.
            e.message ?: e.toString()
        }

    /** The names of the arguments [pattern] uses in [language]. */
    fun argumentsOf(
        language: String,
        pattern: String,
    ): Set<String> =
        try {
            MessageFormat(pattern, Locale.forLanguageTag(language)).argumentNames.toSet()
        } catch (ignored: IllegalArgumentException) {
            // A pattern that does not compile has no arguments to report, and the
            // reason is surfaced by `validate` on the same path.
            emptySet()
        }

    // A plural of `other` alone is right too: its wording does not depend on the number.
    private fun requiredPluralForms(
        language: String,
        message: String,
    ): String? {
        val pattern = MessagePattern(message)
        return (0 until pattern.countParts())
            .asSequence()
            .filter { pattern.getPart(it).run { type == MessagePattern.Part.Type.ARG_START && argType.hasPluralStyle() } }
            .firstNotNullOfOrNull { start ->
                val required = formsIn(language = language, plural = pattern.getPart(start).argType)
                val used = pattern.formsFrom(start)
                required.joinToString(", ").takeUnless { used == setOf(PluralRules.KEYWORD_OTHER) || used == required.toSet() }
            }
    }

    private fun formsIn(
        language: String,
        plural: MessagePattern.ArgType,
    ): List<String> {
        val type = if (plural == MessagePattern.ArgType.SELECTORDINAL) PluralType.ORDINAL else PluralType.CARDINAL
        val forms: Set<String> = PluralRules.forLocale(Locale.forLanguageTag(language), type).keywords
        return PLURAL_FORMS.filter { it in forms }
    }

    // The forms written out in the plural that starts at the part, without exact numbers such as =0.
    private fun MessagePattern.formsFrom(start: Int): Set<String> =
        generateSequence(start + 1) { index ->
            val end = if (getPart(index).type == MessagePattern.Part.Type.MSG_START) getLimitPartIndex(index) else index
            end + 1
        }.takeWhile { it < getLimitPartIndex(start) }
            .map { getPart(it) }
            .filter { it.type == MessagePattern.Part.Type.ARG_SELECTOR }
            .map { getSubstring(it) }
            .filterNot { it.startsWith("=") }
            .toSet()
}
