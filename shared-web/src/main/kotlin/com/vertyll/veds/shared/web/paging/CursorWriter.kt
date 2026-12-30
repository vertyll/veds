package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import jakarta.servlet.http.HttpServletRequest
import tools.jackson.core.JsonGenerator
import tools.jackson.databind.SerializationContext
import tools.jackson.databind.ser.std.StdSerializer

/** Writes a cursor as the whole address of the list the request asks for, at the page that starts there. */
internal class CursorWriter(
    private val seal: CursorSeal,
    private val address: PublicAddress,
    private val request: HttpServletRequest,
) : StdSerializer<PageCursor>(PageCursor::class.java) {
    override fun serialize(
        value: PageCursor,
        generator: JsonGenerator,
        context: SerializationContext,
    ) {
        val page =
            address
                .root()
                .path(request.requestURI)
                .query(request.queryString)
                .replaceQueryParam(CursorSeal.CURSOR)
        if (value != PageCursor.FIRST) {
            page.queryParam(CursorSeal.CURSOR, seal.seal(value, request))
        }
        generator.writeString(page.build().toUriString())
    }
}
