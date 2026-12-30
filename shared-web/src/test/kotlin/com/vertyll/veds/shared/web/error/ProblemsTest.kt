package com.vertyll.veds.shared.web.error

import org.springframework.http.HttpStatus
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The wire shape of a refusal is a contract with every client, so it is pinned here
 * rather than left to whichever service happens to be read first.
 */
class ProblemsTest {
    @Test
    fun `a refusal names the problem by its catalogue key`() {
        val problem = Problems.of(HttpStatus.NOT_FOUND, "task.notFound")

        assertEquals(404, problem.status)
        assertEquals("https://github.com/vertyll/veds/blob/main/docs/problems.md#task-not-found", problem.type.toString())
        assertEquals("Task not found", problem.title)
        assertEquals("task.notFound", problem.properties?.get("code"))
    }

    /** The prose lives in translation-service, so `detail` would only ever be a key pretending to be a sentence. */
    @Test
    fun `a refusal carries no detail`() {
        assertNull(Problems.of(HttpStatus.NOT_FOUND, "task.notFound").detail)
    }

    @Test
    fun `extension members ride along, and none are invented when there are none`() {
        val withParams =
            Problems.of(
                HttpStatus.NOT_FOUND,
                "task.notFound",
                properties = mapOf("params" to mapOf("id" to "42")),
            )
        assertEquals(mapOf("id" to "42"), withParams.properties?.get("params"))

        assertNull(Problems.of(HttpStatus.NOT_FOUND, "task.notFound").properties?.get("params"))
    }

    @Test
    fun `what the status says has no type of its own`() {
        val problem = Problems.of(HttpStatus.FORBIDDEN, Problems.ACCESS_DENIED)

        assertNull(problem.type)
        assertEquals("Forbidden", problem.title)
    }

    @Test
    fun `the problems every service has are described`() {
        val described = Path.of("../docs/problems.md").readText()

        assertContains(described, "## Validation failed")
        assertContains(described, "## Csrf token invalid")
    }
}
