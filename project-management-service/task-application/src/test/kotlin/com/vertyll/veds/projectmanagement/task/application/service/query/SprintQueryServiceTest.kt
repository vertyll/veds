@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.application.service.query

import com.vertyll.veds.projectmanagement.task.application.InMemoryProjectDirectory
import com.vertyll.veds.projectmanagement.task.application.InMemoryRolePermissions
import com.vertyll.veds.projectmanagement.task.application.InMemorySprintRepository
import com.vertyll.veds.projectmanagement.task.application.InMemoryTaskRepository
import com.vertyll.veds.projectmanagement.task.application.membership
import com.vertyll.veds.projectmanagement.task.application.projectRef
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.application.task
import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPlan
import com.vertyll.veds.sharederror.ApiException
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class SprintQueryServiceTest {
    private val tasks = InMemoryTaskRepository()
    private val sprints = InMemorySprintRepository()
    private val directory = InMemoryProjectDirectory()
    private val service =
        SprintQueryService(
            sprintRepository = sprints,
            taskRepository = tasks,
            authorization = TaskAuthorizationService(directory, tasks, InMemoryRolePermissions()),
            clock = Clock.fixed(Instant.parse("2026-01-07T12:00:00Z"), ZoneOffset.UTC),
        )

    private val projectId = projectRef().also { directory.saveProject(it) }.projectId
    private val reader = membership(projectId).also { directory.saveMembership(it) }.userId
    private val planned = Sprint.create(projectId, "Sprint 1", goal = null, startDate = null, endDate = null)

    private fun taskIn(
        sprint: Sprint,
        points: Int,
        completedAt: String? = null,
    ) = tasks.given(
        task(
            projectId,
            plan = TaskPlan(sprintId = sprint.id, storyPoints = points),
            completedAt = completedAt?.let(Instant::parse),
        ),
    )

    @Test
    fun `the burndown falls on the day a task is finished and stays open ahead of today`() {
        val sprint = sprints.given(planned.start(LocalDate.parse("2026-01-05"), LocalDate.parse("2026-01-08"), points = 8))
        taskIn(sprint, points = 3, completedAt = "2026-01-06T09:00:00Z")
        taskIn(sprint, points = 5)

        val burndown = service.getBurndown(sprint.id, reader)

        assertEquals(8, burndown.totalPoints)
        assertEquals(listOf(8, 5, 5, null), burndown.days.map { it.remainingPoints })
        assertEquals(listOf(2, 1, 1, null), burndown.days.map { it.remainingTasks })
    }

    @Test
    fun `a sprint past its end is drawn until today`() {
        val sprint = sprints.given(planned.start(LocalDate.parse("2026-01-05"), LocalDate.parse("2026-01-06"), points = 0))

        assertEquals(3, service.getBurndown(sprint.id, reader).days.size)
    }

    @Test
    fun `a sprint not started has no days`() {
        sprints.given(planned)

        assertTrue(service.getBurndown(planned.id, reader).days.isEmpty())
    }

    @Test
    fun `someone outside the project does not see its sprints`() {
        assertFailsWith<ApiException> { service.getSprints(projectId, Uuid.generateV7().toJavaUuid()) }
    }
}
