@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.infrastructure.project

import com.vertyll.veds.projectmanagement.task.domain.repository.ProjectDirectoryRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.RolePermissionsRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.UserDirectoryRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.IntegrationTestBase
import com.vertyll.veds.projectmanagement.task.infrastructure.ProjectSeed
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class ProjectDirectoryAdapterIntegrationTest(
    private val seed: ProjectSeed,
    private val directory: ProjectDirectoryRepository,
    private val rolePermissions: RolePermissionsRepository,
    private val users: UserDirectoryRepository,
) : IntegrationTestBase() {
    private val ownerId: UUID = Uuid.generateV7().toJavaUuid()

    @Test
    fun `the task module reads a project as the project module stored it`() {
        val projectId = seed.project(ownerId = ownerId, name = "Gemini", hiddenWorkLogEnabled = true)
        val statusId = seed.status(projectId, "Doing")
        val categoryId = seed.category(projectId, "Bug")

        val project = directory.findProject(projectId)

        assertEquals("Gemini", project?.name)
        assertTrue(project?.hiddenWorkLogEnabled == true)
        assertEquals(mapOf("en" to "Doing"), directory.findStatuses(projectId).single { it.statusId == statusId }.names)
        assertEquals(mapOf("en" to "Bug"), directory.findCategories(projectId).single { it.categoryId == categoryId }.names)
    }

    @Test
    fun `a membership carries the code of the role it holds, and that role's grants`() {
        val projectId = seed.project(ownerId = ownerId)
        val memberId = Uuid.generateV7().toJavaUuid()
        seed.member(projectId, memberId, seed.role(ROLE, permissions = setOf("VIEW_TASKS")))

        val membership = directory.findMembership(projectId, memberId)

        assertEquals(ROLE, membership?.roleCode)
        assertEquals(listOf(memberId), directory.findMemberships(projectId).map { it.userId })
        assertEquals(setOf("VIEW_TASKS"), rolePermissions.findByName(ROLE)?.permissions)
    }

    @Test
    fun `an unknown project and an unknown user read as absent`() {
        val unknown = Uuid.generateV7().toJavaUuid()

        assertNull(directory.findProject(unknown))
        assertNull(directory.findMembership(unknown, unknown))
        assertEquals(emptyList(), users.findAllByIds(listOf(unknown)))
    }

    private companion object {
        const val ROLE = "TASK_READER"
    }
}
