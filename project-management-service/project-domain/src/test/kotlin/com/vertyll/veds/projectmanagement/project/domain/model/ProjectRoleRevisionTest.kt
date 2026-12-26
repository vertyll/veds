package com.vertyll.veds.projectmanagement.project.domain.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Events about a role can arrive late or twice; only the revision says which state is newer. */
class ProjectRoleRevisionTest {
    private val role =
        ProjectRole.create(
            code = ProjectRoleCode("REVIEWER"),
            permissions = emptySet(),
            translations = setOf(Translation(language = LanguageTag.of("en"), name = "Reviewer")),
        )

    private fun ProjectRole.announced(
        generation: Long,
        version: Long,
        permissions: Set<String> = setOf("EDIT_PROJECT"),
        isActive: Boolean = true,
    ) = announcedAs(RoleRevision(generation, version), permissions, unrestricted = false, isActive = isActive)

    @Test
    fun `a role iam-service has never announced takes the first state`() {
        val announced = role.announced(generation = 1, version = 0)

        assertEquals(setOf("EDIT_PROJECT"), announced.permissions)
        assertEquals(RoleRevision(1, 0), announced.revision)
    }

    @Test
    fun `an older version leaves the role as it is`() {
        val newer = role.announced(generation = 1, version = 5)

        assertSame(newer, newer.announced(generation = 1, version = 4, permissions = emptySet()))
    }

    @Test
    fun `a late change does not bring a removed role back`() {
        val removed = role.announced(generation = 1, version = 5, permissions = emptySet(), isActive = false)

        assertFalse(removed.announced(generation = 1, version = 4).isActive)
    }

    @Test
    fun `a role created anew under a removed name is active again`() {
        val removed = role.announced(generation = 1, version = 5, permissions = emptySet(), isActive = false)

        assertTrue(removed.announced(generation = 2, version = 0).isActive)
    }
}
