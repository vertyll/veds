package com.vertyll.veds.shared.web.error

import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import java.net.URI

/**
 * Builds the RFC 9457 problem document this platform answers refusals with.
 *
 * One place decides the shape so a servlet service and the reactive gateway
 * cannot drift apart. `type` is the address of the description of the problem in
 * `docs/problems.md`, and `title` its heading, both made from the catalogue key;
 * a problem that says no more than its status has neither, which means
 * `about:blank`. `code` is the key itself, which a client translates, so
 * `detail` is left out: the prose belongs to `translation-service`. So is
 * `instance`, as `X-Flow-ID` already names the one request.
 */
object Problems {
    /** The path leads nowhere. */
    const val NOT_FOUND: String = "common.notFound"

    /** Nobody is signed in. */
    const val NOT_AUTHENTICATED: String = "common.notAuthenticated"

    /** The caller lacks the permission. */
    const val ACCESS_DENIED: String = "common.accessDenied"

    /** The application failed. */
    const val UNEXPECTED_ERROR: String = "common.unexpectedError"

    /** A service cannot be reached. */
    const val SERVICE_UNAVAILABLE: String = "common.serviceUnavailable"

    private val CODES_OF_STATUSES = setOf(NOT_FOUND, NOT_AUTHENTICATED, ACCESS_DENIED, UNEXPECTED_ERROR, SERVICE_UNAVAILABLE)

    private const val DESCRIPTIONS = "https://github.com/vertyll/veds/blob/main/docs/problems.md#"
    private val CATALOG = Regex("""^(common|iam|validation)\.""")
    private val WORD_BOUNDARY = Regex("""\.|(?<=[a-z0-9])(?=[A-Z])""")

    /** A problem detail with [status], the catalogue key [code], and the optional [properties]. */
    fun of(
        status: HttpStatus,
        code: String,
        properties: Map<String, Any> = emptyMap(),
    ): ProblemDetail =
        ProblemDetail.forStatus(status).apply {
            // A fault of the service's own is described to nobody outside it.
            if (code !in CODES_OF_STATUSES && status != HttpStatus.INTERNAL_SERVER_ERROR) {
                val words = code.replace(CATALOG, "").replace(WORD_BOUNDARY, " ").lowercase()
                type = URI.create(DESCRIPTIONS + words.replace(oldChar = ' ', newChar = '-'))
                title = words.replaceFirstChar { it.uppercase() }
            }
            setProperty("code", code)
            properties.forEach { (name, value) -> setProperty(name, value) }
        }
}
