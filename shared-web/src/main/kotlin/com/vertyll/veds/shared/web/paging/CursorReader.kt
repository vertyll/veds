package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import jakarta.servlet.http.HttpServletRequest
import org.springframework.core.convert.converter.Converter

/** Opens the cursor of a request parameter, for the list the request asks for; an empty one is the start. */
internal class CursorReader(
    private val seal: CursorSeal,
    private val request: HttpServletRequest,
) : Converter<String, PageCursor> {
    override fun convert(source: String): PageCursor = if (source.isEmpty()) PageCursor.FIRST else seal.open(source, request)
}
