package com.vertyll.veds.shared.web.flow

import com.vertyll.veds.sharedflow.FlowId
import io.micrometer.context.ThreadLocalAccessor
import org.slf4j.MDC

/**
 * Puts whichever thread a reactive request moves to under the flow id [ReactiveFlowIdFilter] left in
 * the request's Reactor context, so its lines are logged with it. Micrometer's context propagation
 * finds it through `META-INF/services`; a service without that library never loads it.
 */
internal class FlowIdThreadLocalAccessor : ThreadLocalAccessor<String> {
    override fun key(): Any = FlowId.LOG_KEY

    override fun getValue(): String? = MDC.get(FlowId.LOG_KEY)

    override fun setValue(value: String) {
        FlowId.enter(value)
    }

    override fun setValue() {
        FlowId.leave()
    }
}
