package com.vertyll.veds.shared.web.flow

import com.vertyll.veds.sharedflow.FlowId
import org.springframework.core.Ordered
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.WebFilter
import org.springframework.web.server.WebFilterChain
import reactor.core.publisher.Mono

/**
 * What [FlowIdFilter] does for a servlet service, for the gateway: the request goes on to the service
 * behind it with the flow id in its header, and the response returns the id, whoever wrote it.
 *
 * The logging context belongs to a thread, while a reactive request moves between threads, so the id
 * stays in the request's Reactor context, from which [FlowIdThreadLocalAccessor] takes it.
 */
internal class ReactiveFlowIdFilter :
    WebFilter,
    Ordered {
    override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE

    override fun filter(
        exchange: ServerWebExchange,
        chain: WebFilterChain,
    ): Mono<Void> {
        val flowId = FlowId.of(exchange.request.headers.getFirst(FlowId.HEADER))
        exchange.response.beforeCommit { Mono.fromRunnable { exchange.response.headers.set(FlowId.HEADER, flowId) } }
        return chain
            .filter(exchange.mutate().request { it.header(FlowId.HEADER, flowId) }.build())
            .contextWrite { it.put(FlowId.LOG_KEY, flowId) }
    }
}
