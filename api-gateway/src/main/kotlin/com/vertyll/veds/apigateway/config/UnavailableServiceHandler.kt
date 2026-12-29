package com.vertyll.veds.apigateway.config

import com.vertyll.veds.shared.web.error.Problems
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.server.ServerWebExchange
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException

/** Answers a request to a service the gateway cannot connect to, such as one that restarts, with `503`. */
@RestControllerAdvice
internal class UnavailableServiceHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(ConnectException::class, UnknownHostException::class)
    fun handleUnavailableService(
        unreachable: IOException,
        exchange: ServerWebExchange,
    ): ProblemDetail {
        log.warn("No connection for {}: {}", exchange.request.path, unreachable.message)

        return Problems.of(
            status = HttpStatus.SERVICE_UNAVAILABLE,
            code = SERVICE_UNAVAILABLE,
            instance = exchange.request.path.value(),
        )
    }

    private companion object {
        private const val SERVICE_UNAVAILABLE = "common.serviceUnavailable"
    }
}
