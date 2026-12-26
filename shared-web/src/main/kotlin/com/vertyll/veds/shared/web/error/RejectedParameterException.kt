package com.vertyll.veds.shared.web.error

/** A query parameter whose value means nothing here; [GlobalExceptionHandler] answers it with `400`, naming the parameter. */
class RejectedParameterException(
    /** The parameter, as the client sent it. */
    val parameter: String,
) : RuntimeException("rejected request parameter '$parameter'")
