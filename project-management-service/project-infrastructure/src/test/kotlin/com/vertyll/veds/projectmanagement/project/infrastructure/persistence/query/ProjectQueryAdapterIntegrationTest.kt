@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.project.application.command.CreateCategoryCommand
import com.vertyll.veds.projectmanagement.project.application.command.CreateProjectCommand
import com.vertyll.veds.projectmanagement.project.application.command.CreateStatusCommand
import com.vertyll.veds.projectmanagement.project.application.dto.Actor
import com.vertyll.veds.projectmanagement.project.application.port.inbound.command.ProjectCategoryCommandUseCase
import com.vertyll.veds.projectmanagement.project.application.port.inbound.command.ProjectCommandUseCase
import com.vertyll.veds.projectmanagement.project.application.port.inbound.command.ProjectStatusCommandUseCase
import com.vertyll.veds.projectmanagement.project.application.port.outbound.ProjectQueryPort
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSearchCriteria
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortField
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortOrder
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.project.domain.model.Translation
import com.vertyll.veds.projectmanagement.project.infrastructure.IntegrationTestBase
import com.vertyll.veds.sharedpaging.PageRequest
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class ProjectQueryAdapterIntegrationTest(
    private val projectQueries: ProjectQueryPort,
    private val projectCommands: ProjectCommandUseCase,
    private val categoryCommands: ProjectCategoryCommandUseCase,
    private val statusCommands: ProjectStatusCommandUseCase,
) : IntegrationTestBase() {
    private val owner =
        Actor(
            id = Uuid.generateV7().toJavaUuid(),
            email = "owner@example.com",
            firstName = "Ada",
            lastName = "Lovelace",
        )

    private fun project() =
        projectCommands.createProject(
            CreateProjectCommand(
                name = "Apollo",
                description = "To the moon",
                typeId = null,
                iconFileId = null,
            ),
            owner,
        )

    @Test
    fun `a project is read back with its owner`() {
        val created = project()

        val found = projectQueries.findProject(created.id)

        assertNotNull(found)
        assertEquals("Apollo", found.name)
        assertEquals("To the moon", found.description)
        assertEquals(owner.id, found.owner.id)
    }

    @Test
    fun `a project that does not exist is not found`() {
        assertNull(projectQueries.findProject(UUID.randomUUID()))
    }

    @Test
    fun `projects are listed for their members, and only their own when asked`() {
        val created = project()
        val search = { requesterId: UUID, ownedOnly: Boolean ->
            projectQueries
                .searchProjects(
                    ProjectSearchCriteria(requesterId = requesterId, ownedOnly = ownedOnly),
                    PageRequest(limit = 10),
                ).content
                .map { it.id }
        }

        assertEquals(listOf(created.id), search(owner.id, false))
        assertEquals(listOf(created.id), search(owner.id, true))
        assertEquals(emptyList(), search(UUID.randomUUID(), false))
    }

    @Test
    fun `the owner is listed as a member, with the role named in the language asked for`() {
        val created = project()

        val member = projectQueries.findMembers(created.id, POLISH).single()

        assertEquals(owner.id, member.user.id)
        assertEquals(owner.email, member.user.email)
        assertEquals("Ada Lovelace", member.user.displayName)
        assertEquals(created.id, member.project.id)
        assertEquals("pl", member.role.language)
    }

    @Test
    fun `a project's categories are named in the language asked for`() {
        val created = project()
        categoryCommands.createCategory(created.id, CreateCategoryCommand("#FF0000", names("Błąd", "Bug")), owner.id, POLISH)

        val category = projectQueries.findCategories(created.id, POLISH).single()

        assertEquals("Błąd", category.name)
        assertEquals("#FF0000", category.color)
    }

    @Test
    fun `a project's statuses are named in the language asked for`() {
        val created = project()
        statusCommands
            .createStatus(
                created.id,
                CreateStatusCommand("#00FF00", StatusStage.IN_PROGRESS, names("W toku", "In progress")),
                owner.id,
                POLISH,
            )

        val status = projectQueries.findStatuses(created.id, LanguageTag("en")).single()

        assertEquals("In progress", status.name)
        assertEquals("#00FF00", status.color)
    }

    private fun names(
        polish: String,
        english: String,
    ) = setOf(
        Translation(language = POLISH, name = polish, description = null),
        Translation(language = LanguageTag("en"), name = english, description = null),
    )

    @Test
    fun `projects of the same name keep their place from page to page`() {
        val created = List(3) { project().id }
        for (field in ProjectSortField.entries) {
            val criteria = ProjectSearchCriteria(requesterId = owner.id, sort = listOf(ProjectSortOrder(field, descending = true)))

            val pages =
                generateSequence(projectQueries.searchProjects(criteria, PageRequest(limit = 1))) { page ->
                    page.next?.let { projectQueries.searchProjects(criteria, PageRequest(it, limit = 1)) }
                }.toList()

            assertEquals(3, pages.size)
            assertEquals(created.toSet(), pages.flatMap { it.content }.map { it.id }.toSet())
        }
    }

    private companion object {
        private val POLISH = LanguageTag("pl")
    }
}
