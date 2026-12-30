package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import com.vertyll.veds.sharedpaging.PageResult
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.web.util.UriComponentsBuilder
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PagingAutoConfigurationTest {
    private val request =
        MockHttpServletRequest("GET", "/people").apply {
            queryString = "q=a%20b&cursor=old&limit=2"
            setParameter("q", "a b")
            setParameter("limit", "2")
        }
    private val configuration =
        PagingAutoConfiguration(
            PagingProperties(cursorKey = "AQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQE=", publicUrl = "https://api.example"),
        )
    private val mapper = JsonMapper.builder().addModule(configuration.cursorModule(configuration.publicAddress(), request)).build()

    @Test
    fun `links the pages around with the filter`() {
        val next = PageCursor.after(mapOf("id" to 2))
        val page = PageResult(content = listOf(1, 2), totalElements = 3, next = next)

        val answer = mapper.readTree(mapper.writeValueAsString(PagedResponse.of(page)))

        assertEquals("https://api.example/people?q=a%20b&limit=2", answer["first"].asString())
        assertFalse(answer.has("prev"))
        val link = answer["next"].asString()
        assertTrue(link.startsWith("https://api.example/people?q=a%20b&limit=2&cursor="))
        val cursor =
            checkNotNull(
                UriComponentsBuilder
                    .fromUriString(link)
                    .build()
                    .queryParams
                    .getFirst("cursor"),
            )
        assertEquals(next, configuration.cursorReader(request).convert(cursor))
    }

    @Test
    fun `an empty cursor is the start of the list`() {
        assertEquals(PageCursor.FIRST, configuration.cursorReader(request).convert(""))
    }
}
