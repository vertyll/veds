package com.vertyll.veds.shared.web.paging

import org.springframework.web.util.UriComponentsBuilder
import java.net.URI

/**
 * Addresses of the API as its clients reach it. A service knows them from its configuration: the `Host` header says
 * what the client likes, and behind the gateway not even that.
 */
class PublicAddress internal constructor(
    private val properties: PagingProperties,
) {
    /** The address of a resource, by the [segments] of its path. */
    fun of(vararg segments: Any): URI =
        root()
            .pathSegment(*segments.map { it.toString() }.toTypedArray())
            .encode()
            .build()
            .toUri()

    internal fun root(): UriComponentsBuilder = UriComponentsBuilder.fromUriString(properties.publicUrl)
}
