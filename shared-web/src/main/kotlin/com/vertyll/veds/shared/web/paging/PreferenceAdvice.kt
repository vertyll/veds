package com.vertyll.veds.shared.web.paging

import org.springframework.core.MethodParameter
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.converter.HttpMessageConverter
import org.springframework.http.server.ServerHttpRequest
import org.springframework.http.server.ServerHttpResponse
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice

/**
 * Says which preference the page honors (RFC 7240), and tells a cache that a page with the total is not the answer to
 * who did not ask for it.
 */
@RestControllerAdvice
internal class PreferenceAdvice : ResponseBodyAdvice<Any> {
    override fun supports(
        returnType: MethodParameter,
        converterType: Class<out HttpMessageConverter<*>>,
    ): Boolean = returnType.executable.parameters.any { it.getAnnotation(RequestHeader::class.java)?.value == TotalCount.PREFER }

    override fun beforeBodyWrite(
        body: Any?,
        returnType: MethodParameter,
        selectedContentType: MediaType,
        selectedConverterType: Class<out HttpMessageConverter<*>>,
        request: ServerHttpRequest,
        response: ServerHttpResponse,
    ): Any? {
        response.headers.add(HttpHeaders.VARY, TotalCount.PREFER)
        if (TotalCount.isAskedForBy(request.headers[TotalCount.PREFER]?.joinToString(","))) {
            response.headers[TotalCount.PREFERENCE_APPLIED] = TotalCount.PREFERENCE
        }
        return body
    }
}
