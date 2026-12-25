@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.application.service.command

import com.vertyll.veds.projectmanagement.task.application.InMemoryCommentRepository
import com.vertyll.veds.projectmanagement.task.application.InMemoryProjectDirectory
import com.vertyll.veds.projectmanagement.task.application.InMemoryRolePermissions
import com.vertyll.veds.projectmanagement.task.application.InMemorySprintRepository
import com.vertyll.veds.projectmanagement.task.application.InMemoryTaskRepository
import com.vertyll.veds.projectmanagement.task.application.InMemoryUserDirectory
import com.vertyll.veds.projectmanagement.task.application.RecordingTaskEventPublisher
import com.vertyll.veds.projectmanagement.task.application.command.BatchDeleteTasksCommand
import com.vertyll.veds.projectmanagement.task.application.command.ChangeTaskAssigneesCommand
import com.vertyll.veds.projectmanagement.task.application.command.ChangeTaskStatusCommand
import com.vertyll.veds.projectmanagement.task.application.command.CreateTaskCommand
import com.vertyll.veds.projectmanagement.task.application.command.PlaceTaskCommand
import com.vertyll.veds.projectmanagement.task.application.command.UpdateTaskCommand
import com.vertyll.veds.projectmanagement.task.application.dto.Actor
import com.vertyll.veds.projectmanagement.task.application.membership
import com.vertyll.veds.projectmanagement.task.application.projectRef
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.application.service.TaskReferenceValidator
import com.vertyll.veds.projectmanagement.task.application.statusRef
import com.vertyll.veds.projectmanagement.task.application.task
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.model.TaskComment
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPlan
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.sharederror.ApiException
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class TaskCommandServiceTest {
    private val tasks = InMemoryTaskRepository()
    private val comments = InMemoryCommentRepository()
    private val directory = InMemoryProjectDirectory()
    private val users = InMemoryUserDirectory()
    private val events = RecordingTaskEventPublisher()

    private val sprints = InMemorySprintRepository()
    private val roles = InMemoryRolePermissions()

    private val service =
        TaskCommandService(
            taskRepository = tasks,
            commentRepository = comments,
            userDirectory = users,
            authorization = TaskAuthorizationService(directory, tasks, roles),
            references = TaskReferenceValidator(directory, tasks, sprints),
            eventPublisher = events,
        )

    private val project = projectRef().also { directory.saveProject(it) }
    private val projectId = project.projectId

    private val actor = Actor(id = Uuid.generateV7().toJavaUuid(), email = "ada@example.com", firstName = "Ada", lastName = "Lovelace")

    init {
        directory.saveMembership(membership(projectId, actor.id, roleCode = "MANAGER"))
    }

    private val todo = statusRef(projectId, name = "To do").also { directory.saveStatus(it) }
    private val done = statusRef(projectId, name = "Done", completed = true).also { directory.saveStatus(it) }

    private fun createCommand(
        statusId: UUID? = null,
        assigneeIds: Set<UUID> = emptySet(),
        plan: TaskPlan = TaskPlan(),
    ) = CreateTaskCommand(
        projectId = projectId,
        name = FIX_THE_THING,
        description = null,
        priority = TaskPriority.MEDIUM,
        plan = plan,
        statusId = statusId,
        categoryIds = emptySet(),
        assigneeIds = assigneeIds,
        accessRoleId = null,
        attachmentIds = emptySet(),
    )

    private fun updateCommand(
        name: String = FIX_THE_THING,
        statusId: UUID? = null,
        assigneeIds: Set<UUID> = emptySet(),
        priority: TaskPriority = TaskPriority.MEDIUM,
        plan: TaskPlan = TaskPlan(),
    ) = UpdateTaskCommand(
        name = name,
        description = null,
        priority = priority,
        plan = plan,
        statusId = statusId,
        categoryIds = emptySet(),
        assigneeIds = assigneeIds,
        accessRoleId = null,
        attachmentIds = emptySet(),
    )

    @Test
    fun `a task is stored against its project and creator`() {
        val response = service.createTask(createCommand(), actor)

        val stored = tasks.findById(response.id)!!
        assertEquals(projectId, stored.projectId)
        assertEquals(actor.id, stored.createdBy)
        assertEquals(FIX_THE_THING, stored.name)
    }

    @Test
    fun `creating a task announces it`() {
        val response = service.createTask(createCommand(), actor)

        assertEquals(listOf("TaskCreated(${response.id})"), events.published)
    }

    @Test
    fun `the creator is recorded in the user directory`() {
        service.createTask(createCommand(), actor)

        assertNotNull(users.findById(actor.id))
    }

    @Test
    fun `a status from another project cannot be used`() {
        val elsewhere = statusRef(Uuid.generateV7().toJavaUuid()).also { directory.saveStatus(it) }

        val error = assertFailsWith<ApiException> { service.createTask(createCommand(statusId = elsewhere.statusId), actor) }

        assertEquals(TaskError.STATUS_NOT_IN_PROJECT, error.error)
        assertTrue(tasks.stored.isEmpty())
    }

    @Test
    fun `someone who is not a member cannot create a task`() {
        val outsider = Actor(Uuid.generateV7().toJavaUuid(), "out@example.com", null, null)

        assertFailsWith<ApiException> { service.createTask(createCommand(), outsider) }

        assertTrue(tasks.stored.isEmpty())
        assertTrue(events.published.isEmpty())
    }

    private fun givenTask(
        statusId: UUID? = null,
        assigneeIds: Set<UUID> = emptySet(),
    ) = task(projectId, createdBy = actor.id, statusId = statusId, assigneeIds = assigneeIds).also { tasks.given(it) }

    @Test
    fun `updating replaces the editable fields`() {
        val existing = givenTask()

        service.updateTask(existing.id, updateCommand(name = "Fix it properly", priority = TaskPriority.HIGH), actor, 0L)

        val stored = tasks.findById(existing.id)!!
        assertEquals("Fix it properly", stored.name)
        assertEquals(TaskPriority.HIGH, stored.priority)
    }

    @Test
    fun `gaining an assignee is announced`() {
        val existing = givenTask()
        val assignee = membership(projectId).also { directory.saveMembership(it) }

        service.updateTask(existing.id, updateCommand(assigneeIds = setOf(assignee.userId)), actor, 0L)

        assertEquals(listOf("TaskAssigned(${existing.id},1)"), events.published)
    }

    @Test
    fun `an edit that does not touch the assignees announces nothing`() {
        val assignee = membership(projectId).also { directory.saveMembership(it) }
        val existing = givenTask(assigneeIds = setOf(assignee.userId))

        service.updateTask(existing.id, updateCommand(name = "Reworded", assigneeIds = setOf(assignee.userId)), actor, 0L)

        assertTrue(events.published.isEmpty())
    }

    @Test
    fun `moving a task to another status is announced`() {
        val existing = givenTask(statusId = todo.statusId)

        service.updateTask(existing.id, updateCommand(statusId = done.statusId), actor, 0L)

        assertEquals(listOf("TaskStatusChanged(${existing.id},${done.statusId})"), events.published)
    }

    @Test
    fun `an update against a stale version is refused`() {
        val existing = givenTask()

        val error = assertFailsWith<ApiException> { service.updateTask(existing.id, updateCommand(name = "New"), actor, 9L) }

        assertEquals(TaskError.VERSION_MISMATCH, error.error)
        assertEquals(FIX_THE_THING, tasks.findById(existing.id)!!.name)
    }

    @Test
    fun `an assignee who is not a member is refused`() {
        val existing = givenTask()

        val error =
            assertFailsWith<ApiException> {
                service.updateTask(
                    existing.id,
                    updateCommand(assigneeIds = setOf(Uuid.generateV7().toJavaUuid())),
                    actor,
                    0L,
                )
            }

        assertEquals(TaskError.ASSIGNEE_NOT_A_MEMBER, error.error)
    }

    @Test
    fun `changing the status moves the task and announces it`() {
        val existing = givenTask(statusId = todo.statusId)

        service.changeStatus(existing.id, ChangeTaskStatusCommand(done.statusId), actor, 0L)

        assertEquals(done.statusId, tasks.findById(existing.id)!!.statusId)
        assertEquals(listOf("TaskStatusChanged(${existing.id},${done.statusId})"), events.published)
    }

    @Test
    fun `dropping a task back into its own column announces nothing`() {
        val existing = givenTask(statusId = todo.statusId)

        service.changeStatus(existing.id, ChangeTaskStatusCommand(todo.statusId), actor, 0L)

        assertTrue(events.published.isEmpty())
    }

    @Test
    fun `changing the assignees replaces them and announces it`() {
        val created = service.createTask(createCommand(), actor)
        events.published.clear()

        val changed = service.changeAssignees(created.id, ChangeTaskAssigneesCommand(setOf(actor.id)), actor, created.version)

        assertEquals(listOf(actor.id), changed.assignees.map { it.id })
        assertEquals(listOf("TaskAssigned(${created.id},1)"), events.published)
    }

    @Test
    fun `the same assignees announce nothing`() {
        val created = service.createTask(createCommand(assigneeIds = setOf(actor.id)), actor)
        events.published.clear()

        service.changeAssignees(created.id, ChangeTaskAssigneesCommand(setOf(actor.id)), actor, created.version)

        assertTrue(events.published.isEmpty())
    }

    @Test
    fun `somebody outside the project is not given a task`() {
        val created = service.createTask(createCommand(), actor)
        val outsider = Uuid.generateV7().toJavaUuid()

        val error =
            assertFailsWith<ApiException> {
                service.changeAssignees(created.id, ChangeTaskAssigneesCommand(setOf(outsider)), actor, created.version)
            }

        assertEquals(TaskError.ASSIGNEE_NOT_A_MEMBER, error.error)
    }

    @Test
    fun `a status from another project cannot be moved to`() {
        val existing = givenTask(statusId = todo.statusId)
        val elsewhere = statusRef(Uuid.generateV7().toJavaUuid()).also { directory.saveStatus(it) }

        assertFailsWith<ApiException> { service.changeStatus(existing.id, ChangeTaskStatusCommand(elsewhere.statusId), actor, 0L) }

        assertEquals(todo.statusId, tasks.findById(existing.id)!!.statusId)
    }

    @Test
    fun `archiving deactivates the task, drops its comments and announces it`() {
        val existing = givenTask()
        comments
            .given(
                TaskComment(taskId = existing.id, authorId = actor.id, content = "Working on it", visibility = CommentVisibility.PROJECT),
            )

        service.archiveTask(existing.id, actor, 0L)

        assertTrue(!tasks.findById(existing.id)!!.isActive)
        assertTrue(comments.stored.values.none { it.taskId == existing.id })
        assertEquals(listOf("TaskArchived(${existing.id})"), events.published)
    }

    @Test
    fun `archiving an already archived task is refused`() {
        val archived = task(projectId, createdBy = actor.id).archive().also { tasks.given(it) }

        val error = assertFailsWith<ApiException> { service.archiveTask(archived.id, actor, 0L) }

        assertEquals(TaskError.TASK_ARCHIVED, error.error)
        assertTrue(events.published.isEmpty())
    }

    @Test
    fun `archiving against a stale version is refused`() {
        val existing = givenTask()

        assertFailsWith<ApiException> { service.archiveTask(existing.id, actor, 9L) }

        assertTrue(tasks.findById(existing.id)!!.isActive)
    }

    @Test
    fun `a batch archives every task and announces each one`() {
        val first = givenTask()
        val second = givenTask()

        val archived = service.archiveTasks(BatchDeleteTasksCommand(setOf(first.id, second.id)), actor)

        assertEquals(2, archived)
        assertTrue(tasks.stored.values.none { it.isActive })
        assertEquals(2, events.published.count { it.startsWith("TaskArchived") })
    }

    @Test
    fun `an empty batch does nothing`() {
        assertEquals(0, service.archiveTasks(BatchDeleteTasksCommand(emptySet()), actor))
        assertTrue(events.published.isEmpty())
    }

    @Test
    fun `a batch containing an unreachable task archives nothing`() {
        val mine = givenTask()
        val elsewhere = task(Uuid.generateV7().toJavaUuid()).also { tasks.given(it) }

        assertFailsWith<ApiException> { service.archiveTasks(BatchDeleteTasksCommand(setOf(mine.id, elsewhere.id)), actor) }

        assertTrue(tasks.findById(mine.id)!!.isActive)
        assertTrue(events.published.isEmpty())
    }

    private fun ranked(
        number: Int,
        rank: Long,
        plan: TaskPlan = TaskPlan(),
    ) = task(projectId, number = number, createdBy = actor.id, rank = rank, plan = plan).also { tasks.given(it) }

    private fun orderOfNumbers() =
        tasks.stored.values
            .sortedBy { it.rank }
            .map { it.number }

    @Test
    fun `a new task goes after the others`() {
        ranked(number = 1, rank = 10)

        val created = service.createTask(createCommand(), actor)

        assertEquals(listOf(1, created.number), orderOfNumbers())
    }

    @Test
    fun `a task placed before another lands between it and the one above`() {
        ranked(number = 1, rank = 100)
        val second = ranked(number = 2, rank = 200)
        val third = ranked(number = 3, rank = 300)

        service.placeTask(third.id, PlaceTaskCommand(statusId = null, sprintId = null, beforeTaskId = second.id), actor, 0L)

        assertEquals(listOf(1, 3, 2), orderOfNumbers())
    }

    @Test
    fun `when no room is left between two tasks the ranks are spread again`() {
        ranked(number = 1, rank = 1)
        val second = ranked(number = 2, rank = 2)
        val third = ranked(number = 3, rank = 3)

        service.placeTask(third.id, PlaceTaskCommand(statusId = null, sprintId = null, beforeTaskId = second.id), actor, 0L)

        assertEquals(listOf(1, 3, 2), orderOfNumbers())
    }

    @Test
    fun `placing a task in a finished status completes it and announces the move`() {
        val moved = ranked(number = 1, rank = 1)

        val placed = service.placeTask(moved.id, PlaceTaskCommand(done.statusId, sprintId = null, beforeTaskId = null), actor, 0L)

        assertNotNull(placed.completedAt)
        assertEquals(listOf("TaskStatusChanged(${moved.id},${done.statusId})"), events.published)
    }

    @Test
    fun `leaving a finished status opens the task again`() {
        val finished = service.createTask(createCommand(statusId = done.statusId), actor)
        assertNotNull(finished.completedAt)

        val reopened = service.changeStatus(finished.id, ChangeTaskStatusCommand(todo.statusId), actor)

        assertNull(reopened.completedAt)
    }

    @Test
    fun `an epic cannot be placed in a sprint`() {
        val epic = ranked(number = 1, rank = 1, plan = TaskPlan(type = TaskType.EPIC))
        val sprint = sprints.given(Sprint.create(projectId, "Sprint 1", goal = null, startsOn = null, endsOn = null))

        val error =
            assertFailsWith<ApiException> {
                service.placeTask(epic.id, PlaceTaskCommand(statusId = null, sprintId = sprint.id, beforeTaskId = null), actor, 0L)
            }

        assertEquals(TaskError.EPIC_STANDS_ALONE, error.error)
    }

    @Test
    fun `only an epic of the same project can group a task`() {
        val plain = ranked(number = 1, rank = 1)

        val error =
            assertFailsWith<ApiException> { service.createTask(createCommand(plan = TaskPlan(epicId = plain.id)), actor) }

        assertEquals(TaskError.EPIC_NOT_IN_PROJECT, error.error)
    }

    @Test
    fun `a sprint of another project is refused`() {
        val elsewhere =
            sprints.given(Sprint.create(Uuid.generateV7().toJavaUuid(), "Sprint 1", goal = null, startsOn = null, endsOn = null))

        val error =
            assertFailsWith<ApiException> { service.createTask(createCommand(plan = TaskPlan(sprintId = elsewhere.id)), actor) }

        assertEquals(TaskError.SPRINT_NOT_IN_PROJECT, error.error)
    }

    @Test
    fun `the tasks of an archived epic go on without one`() {
        val epic = ranked(number = 1, rank = 1, plan = TaskPlan(type = TaskType.EPIC))
        val child = ranked(number = 2, rank = 2, plan = TaskPlan(epicId = epic.id, storyPoints = 3))

        service.archiveTask(epic.id, actor, 0L)

        assertEquals(TaskPlan(storyPoints = 3), tasks.findById(child.id)!!.plan)
    }

    @Test
    fun `an epic turned into a task lets go of its tasks`() {
        val epic = ranked(number = 1, rank = 1, plan = TaskPlan(type = TaskType.EPIC))
        val child = ranked(number = 2, rank = 2, plan = TaskPlan(epicId = epic.id))

        service.updateTask(epic.id, updateCommand(plan = TaskPlan(type = TaskType.STORY)), actor, 0L)

        assertNull(tasks.findById(child.id)!!.plan.epicId)
    }
}

private const val FIX_THE_THING = "Fix the thing"
