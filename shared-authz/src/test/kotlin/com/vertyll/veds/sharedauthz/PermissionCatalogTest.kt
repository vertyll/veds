package com.vertyll.veds.sharedauthz

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal class PermissionCatalogTest {
    @Test
    fun `a catalog keeps the order its permissions were declared in`() {
        val catalog =
            permissions("task") {
                permission("VIEW_TASKS")
                permission("MANAGE_TASKS")
                permission("COMMENT")
            }

        assertEquals(listOf("VIEW_TASKS", "MANAGE_TASKS", "COMMENT"), catalog.names.toList())
    }

    @Test
    fun `declaring the same permission twice is refused`() {
        val error =
            assertFailsWith<IllegalArgumentException> {
                permissions("task") {
                    permission("VIEW_TASKS")
                    permission("VIEW_TASKS")
                }
            }

        assertTrue(error.message!!.contains("duplicate"))
    }

    @Test
    fun `a permission name must be upper snake case`() {
        assertFailsWith<IllegalArgumentException> { permissions("task") { permission("viewTasks") } }
        assertFailsWith<IllegalArgumentException> { permissions("task") { permission("VIEW-TASKS") } }
    }

    @Test
    fun `a module must declare at least one permission`() {
        assertFailsWith<IllegalArgumentException> { permissions("task") {} }
    }
}
