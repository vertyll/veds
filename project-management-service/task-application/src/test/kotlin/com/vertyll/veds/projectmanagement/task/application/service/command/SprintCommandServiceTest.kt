package com.vertyll.veds.projectmanagement.task.application.service.command

import com.vertyll.veds.projectmanagement.task.application.InMemoryProjectDirectory
import com.vertyll.veds.projectmanagement.task.application.InMemoryRolePermissions
import com.vertyll.veds.projectmanagement.task.application.InMemorySprintRepository
import com.vertyll.veds.projectmanagement.task.application.InMemoryTaskRepository
import com.vertyll.veds.projectmanagement.task.application.command.CompleteSprintCommand
import com.vertyll.veds.projectmanagement.task.application.command.DescribeSprintCommand
import com.vertyll.veds.projectmanagement.task.application.command.StartSprintCommand
import com.vertyll.veds.projectmanagement.task.application.dto.SprintOutcomeResponse
import com.vertyll.veds.projectmanagement.task.application.membership
import com.vertyll.veds.projectmanagement.task.application.projectRef
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.application.service.TaskReferenceValidator
import com.vertyll.veds.projectmanagement.task.application.task
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.SprintState
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPlan
import com.vertyll.veds.sharederror.ApiException
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class SprintCommandServiceTest {
    private val tasks = InMemoryTaskRepository()
    private val sprints = InMemorySprintRepository()
    private val directory = InMemoryProjectDirectory()

    private val service =
        SprintCommandService(
            sprintRepository = sprints,
            taskRepository = tasks,
            authorization = TaskAuthorizationService(directory, tasks, InMemoryRolePermissions()),
            references = TaskReferenceValidator(directory, tasks, sprints),
        )

    private val projectId = projectRef().also { directory.saveProject(it) }.projectId
    private val manager = membership(projectId, roleCode = "MANAGER").also { directory.saveMembership(it) }.userId
    private val dates = StartSprintCommand(startDate = LocalDate.parse("2026-01-05"), endDate = LocalDate.parse("2026-01-16"))

    private fun planned(name: String = "Sprint 1") =
        service.createSprint(projectId, DescribeSprintCommand(name, goal = null, startDate = null, endDate = null), manager)

    private fun taskIn(
        sprintId: UUID,
        points: Int,
        completed: Boolean = false,
    ) = task(projectId, plan = TaskPlan(sprintId = sprintId, storyPoints = points))
        .markCompleted(completed)
        .also { tasks.given(it) }

    @Test
    fun `starting a sprint fixes what the team committed to`() {
        val sprint = planned()
        taskIn(sprint.id, points = 3)
        taskIn(sprint.id, points = 5)

        val started = service.startSprint(sprint.id, dates, manager)

        assertEquals(SprintState.ACTIVE, started.state)
        assertEquals(8, started.committedPoints)
    }

    @Test
    fun `a project runs one sprint at a time`() {
        service.startSprint(planned().id, dates, manager)

        val error = assertFailsWith<ApiException> { service.startSprint(planned("Sprint 2").id, dates, manager) }

        assertEquals(TaskError.SPRINT_ALREADY_ACTIVE, error.error)
    }

    @Test
    fun `completing a sprint keeps what was finished and moves the rest on`() {
        val sprint = planned()
        val next = planned("Sprint 2")
        val finished = taskIn(sprint.id, points = 3, completed = true)
        val unfinished = taskIn(sprint.id, points = 5)
        service.startSprint(sprint.id, dates, manager)

        val completed = service.completeSprint(sprint.id, CompleteSprintCommand(next.id), manager)

        assertEquals(SprintOutcomeResponse(totalTasks = 2, completedTasks = 1, totalPoints = 8, completedPoints = 3), completed.outcome)
        assertEquals(sprint.id, tasks.findById(finished.id)!!.plan.sprintId)
        assertEquals(next.id, tasks.findById(unfinished.id)!!.plan.sprintId)
    }

    @Test
    fun `without a next sprint the unfinished tasks return to the backlog`() {
        val sprint = planned()
        val unfinished = taskIn(sprint.id, points = 5)
        service.startSprint(sprint.id, dates, manager)

        service.completeSprint(sprint.id, CompleteSprintCommand(nextSprintId = null), manager)

        assertNull(tasks.findById(unfinished.id)!!.plan.sprintId)
    }

    @Test
    fun `a sprint cannot hand its tasks to itself`() {
        val sprint = planned()
        service.startSprint(sprint.id, dates, manager)

        val error = assertFailsWith<ApiException> { service.completeSprint(sprint.id, CompleteSprintCommand(sprint.id), manager) }

        assertEquals(TaskError.SPRINT_CLOSED, error.error)
    }

    @Test
    fun `only a running sprint can be completed`() {
        val error = assertFailsWith<ApiException> { service.completeSprint(planned().id, CompleteSprintCommand(null), manager) }

        assertEquals(TaskError.SPRINT_NOT_ACTIVE, error.error)
    }

    @Test
    fun `deleting a planned sprint returns its tasks to the backlog`() {
        val sprint = planned()
        val inSprint = taskIn(sprint.id, points = 1)

        service.deleteSprint(sprint.id, manager)

        assertTrue(sprints.stored.isEmpty())
        assertNull(tasks.findById(inSprint.id)!!.plan.sprintId)
    }

    @Test
    fun `a sprint that ran is not deleted`() {
        val sprint = planned()
        service.startSprint(sprint.id, dates, manager)

        val error = assertFailsWith<ApiException> { service.deleteSprint(sprint.id, manager) }

        assertEquals(TaskError.SPRINT_NOT_PLANNED, error.error)
    }

    @Test
    fun `renaming a running sprint keeps its dates`() {
        val sprint = planned()
        service.startSprint(sprint.id, dates, manager)

        val renamed =
            service.updateSprint(sprint.id, DescribeSprintCommand("Launch", goal = "Ship", startDate = null, endDate = null), manager)

        assertEquals("Launch", renamed.name)
        assertEquals(dates.endDate, renamed.endDate)
    }

    @Test
    fun `a running sprint does not get a start after the end it keeps`() {
        val sprint = planned()
        service.startSprint(sprint.id, dates, manager)
        val late = DescribeSprintCommand("Sprint 1", goal = null, startDate = dates.endDate.plusDays(1), endDate = null)

        val error = assertFailsWith<ApiException> { service.updateSprint(sprint.id, late, manager) }

        assertEquals(TaskError.SPRINT_DATES_OUT_OF_ORDER, error.error)
    }

    @Test
    fun `someone who may not manage tasks cannot plan a sprint`() {
        val client = membership(projectId, roleCode = "CLIENT").also { directory.saveMembership(it) }.userId

        assertFailsWith<ApiException> {
            service.createSprint(projectId, DescribeSprintCommand("Sprint", null, null, null), client)
        }
        assertTrue(sprints.stored.isEmpty())
    }
}
