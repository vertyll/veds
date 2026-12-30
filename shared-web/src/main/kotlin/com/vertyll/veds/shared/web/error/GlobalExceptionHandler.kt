package com.vertyll.veds.shared.web.error

import com.vertyll.veds.sharederror.ApiException
import com.vertyll.veds.sharederror.ErrorKind
import org.slf4j.LoggerFactory
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.security.authorization.AuthorizationDeniedException
import org.springframework.web.ErrorResponse
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import tools.jackson.databind.DatabindException

/**
 * Answers every refusal as an RFC 9457 problem document, whichever service threw it.
 *
 * A caller sees one media type — `application/problem+json` — and one identity per
 * kind of failure, so the front-end handles a refusal from any service the same
 * way. What changes is the key, and that comes from the service's own catalogue.
 *
 * `type` is the address of the problem's description; `code` is the catalogue key, by
 * which a client looks up its translation. `detail` is left out on
 * purpose: RFC 9457 wants prose there, and the prose belongs to
 * `translation-service`, which resolves `code` in the reader's own language.
 *
 * Spring's own failures — an unsupported method, a missing parameter — answer in
 * the same shape through `spring.mvc.problemdetails.enabled`, defaulted on in
 * `shared-web-config.yml`. A rejected body, field or parameter is handled here
 * instead, as a validation problem naming the rejected fields where there are any.
 * This advice runs first so those win over Boot's.
 *
 * Registered by [ErrorHandlingAutoConfiguration]; a service that needs to differ
 * declares its own `@RestControllerAdvice` at a higher precedence.
 */
@RestControllerAdvice
@Order(GlobalExceptionHandler.ADVICE_ORDER)
class GlobalExceptionHandler {
    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    /** Answers a refusal with the status of its [ErrorKind] and its catalogue key. */
    @ExceptionHandler(ApiException::class)
    fun handleApiException(ex: ApiException): ProblemDetail {
        if (ex.error.kind == ErrorKind.MISCONFIGURED) {
            log.error("Misconfiguration: {} params={}", ex.error.key, ex.params, ex)
        } else {
            log.debug("Rejected request: {} params={}", ex.error.key, ex.params, ex)
        }

        return Problems.of(
            status = ErrorHttpStatusMapper.toStatus(ex.error.kind),
            code = ex.error.key,
            properties = if (ex.params.isEmpty()) emptyMap() else mapOf("params" to ex.params),
        )
    }

    /** Answers a refused authorization with `403`. */
    @ExceptionHandler(AuthorizationDeniedException::class)
    fun handleAccessDenied(ex: AuthorizationDeniedException): ProblemDetail {
        log.debug("Access denied: {}", ex.message)

        return Problems.of(HttpStatus.FORBIDDEN, Problems.ACCESS_DENIED)
    }

    /** Answers a request that failed validation with `400` and the fields at fault. */
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationExceptions(ex: MethodArgumentNotValidException): ProblemDetail {
        val fields =
            ex.bindingResult.fieldErrors.associate { error ->
                // A value of the wrong type carries Spring's own sentence, not a key of the catalogue.
                FieldNames.inApi(error.field) to (error.defaultMessage?.takeUnless { error.isBindingFailure } ?: INVALID_VALUE)
            }
        log.debug("Validation rejected: {}", fields)

        return validationProblem(fields)
    }

    /** Answers a parameter of the wrong type with `400`, and an identifier in the path that is none with `404`. */
    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(ex: MethodArgumentTypeMismatchException): ProblemDetail {
        log.debug("Unparseable request parameter '{}': {}", ex.name, ex.value)

        if (ex.parameter.hasParameterAnnotation(PathVariable::class.java)) return Problems.of(HttpStatus.NOT_FOUND, Problems.NOT_FOUND)
        return validationProblem(mapOf(ex.name to INVALID_VALUE))
    }

    /** Answers a parameter whose value means nothing with `400`. */
    @ExceptionHandler(RejectedParameterException::class)
    fun handleRejectedParameter(ex: RejectedParameterException): ProblemDetail {
        log.debug("Rejected request parameter '{}'", ex.parameter)

        return validationProblem(mapOf(ex.parameter to INVALID_VALUE))
    }

    /** Answers a body that cannot be read with `400`, naming the field whose value could not be, where there is one. */
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadableBody(ex: HttpMessageNotReadableException): ProblemDetail {
        log.debug("Unreadable request body: {}", ex.message)

        val field = (ex.cause as? DatabindException)?.let { FieldNames.ofPath(it.path) }
        return validationProblem(if (field == null) emptyMap() else mapOf(field to INVALID_VALUE))
    }

    /**
     * The last resort, and deliberately not the first.
     *
     * This advice runs ahead of Boot's so the handlers above win, which means Spring's
     * own failures arrive here too. Those already carry the status they deserve — an
     * unknown path is a `404`, not a `500` — and their document is Spring's to build,
     * so it is passed through untouched. Only what nothing recognized is a `500`.
     *
     * Such a document carries no `code`: that member names a key in a service's error
     * catalogue, and a request rejected before it reached the application has no entry
     * in one. A client reads `status` for these, which is what it means.
     */
    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ProblemDetail {
        if (ex is ErrorResponse) {
            log.debug("Rejected by the framework: {} {}", ex.statusCode, ex.javaClass.simpleName)
            return ex.body
        }

        log.error("Unhandled exception", ex)

        return Problems.of(HttpStatus.INTERNAL_SERVER_ERROR, Problems.UNEXPECTED_ERROR)
    }

    private fun validationProblem(fields: Map<String, String>): ProblemDetail =
        Problems.of(
            status = HttpStatus.BAD_REQUEST,
            code = VALIDATION_FAILED,
            properties = if (fields.isEmpty()) emptyMap() else mapOf("fields" to fields),
        )

    /** The order of this advice among the others. */
    companion object {
        /**
         * Ahead of Boot's own problem-detail advice so the handlers here win, and
         * short of the highest precedence so a service can still put its own in
         * front of this one.
         */
        const val ADVICE_ORDER: Int = Ordered.HIGHEST_PRECEDENCE + 10

        private const val VALIDATION_FAILED = "common.validationFailed"
        private const val INVALID_VALUE = "common.invalidValue"
    }
}
