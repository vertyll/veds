package com.vertyll.veds.shared.web.flow

import com.vertyll.veds.sharedflow.FlowId
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Has a request handled under the flow id it came with, or under a new one, and returns the id with
 * the response, so that whoever reports a fault can say which request it was.
 */
internal class FlowIdFilter : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val flowId = FlowId.of(response.getHeader(FlowId.HEADER) ?: request.getHeader(FlowId.HEADER))
        response.setHeader(FlowId.HEADER, flowId)
        FlowId.within(flowId) { filterChain.doFilter(request, response) }
    }

    /** What an asynchronous request does after its thread was given back is logged under the same id. */
    override fun shouldNotFilterAsyncDispatch(): Boolean = false

    /** So is the error page the container forwards to. */
    override fun shouldNotFilterErrorDispatch(): Boolean = false
}
