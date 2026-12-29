package com.vertyll.veds.sharedflow

import org.slf4j.MDC
import java.util.UUID

/**
 * The id of one request, the same in every service it goes through, so that what the request
 * caused is found in all of their logs. It travels in the [HEADER] of a call and with every
 * message, and stands in the logging context under [LOG_KEY] while a thread works on the request.
 *
 * It names a request, not a person or a saga, and nothing is decided by it.
 */
object FlowId {
    /** The HTTP header the id travels in. */
    const val HEADER: String = "X-Flow-ID"

    /** The key of the logging context (MDC) the id stands under, which the log pattern prints. */
    const val LOG_KEY: String = "flow_id"

    /** The longest id taken from a caller. */
    const val MAX_LENGTH: Int = 128

    private val FORM = Regex("[a-zA-Z0-9/+_=-]{1,$MAX_LENGTH}")

    /**
     * The id to go on with: the [received] one, or a new one where there is none. An id comes from
     * outside and is written to the log, so one that is too long or holds any other character, such
     * as a line break, gives way to a new one too.
     */
    fun of(received: String?): String = received?.takeIf(FORM::matches) ?: UUID.randomUUID().toString()

    /** The id this thread works under, or a new one where it works on no request, such as in a scheduled job. */
    fun current(): String = of(MDC.get(LOG_KEY))

    /** Puts this thread under [flowId], until [leave]. */
    fun enter(flowId: String) {
        MDC.put(LOG_KEY, flowId)
    }

    /** Ends what [enter] began, so a pooled thread does not carry the id on to its next work. */
    fun leave() {
        MDC.remove(LOG_KEY)
    }

    /** Runs [block] under [flowId]. */
    inline fun <T> within(
        flowId: String,
        block: () -> T,
    ): T {
        enter(flowId)
        try {
            return block()
        } finally {
            leave()
        }
    }
}
