package com.vertyll.veds.projectmanagement.task.application.service.command

import com.vertyll.veds.projectmanagement.task.application.InMemoryProjectDirectory
import com.vertyll.veds.projectmanagement.task.application.InMemoryRolePermissions
import com.vertyll.veds.projectmanagement.task.application.InMemoryTaskLinkRepository
import com.vertyll.veds.projectmanagement.task.application.InMemoryTaskRepository
import com.vertyll.veds.projectmanagement.task.application.command.LinkTasksCommand
import com.vertyll.veds.projectmanagement.task.application.membership
import com.vertyll.veds.projectmanagement.task.application.projectRef
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.application.task
import com.vertyll.veds.projectmanagement.task.domain.error.TaskError
import com.vertyll.veds.projectmanagement.task.domain.model.TaskLinkType
import com.vertyll.veds.sharederror.ApiException
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal class TaskLinkCommandServiceTest {
    private val tasks = InMemoryTaskRepository()
    private val links = InMemoryTaskLinkRepository()
    private val directory = InMemoryProjectDirectory()
    private val service = TaskLinkCommandService(links, TaskAuthorizationService(directory, tasks, InMemoryRolePermissions()))

    private val projectId = projectRef().also { directory.saveProject(it) }.projectId
    private val manager = membership(projectId, roleCode = "MANAGER").also { directory.saveMembership(it) }.userId
    private val first = task(projectId, number = 1).also { tasks.given(it) }
    private val second = task(projectId, number = 2).also { tasks.given(it) }

    @Test
    fun `a task is linked to another and unlinked`() {
        service.linkTasks(first.id, LinkTasksCommand(second.id, TaskLinkType.BLOCKS), manager)

        val link = links.findAllByTaskId(second.id).single()
        assertEquals(first.id, link.sourceId)

        service.unlinkTasks(link.id, manager)
        assertTrue(links.stored.isEmpty())
    }

    @Test
    fun `the same link the other way around is refused`() {
        service.linkTasks(first.id, LinkTasksCommand(second.id, TaskLinkType.RELATES_TO), manager)

        val error =
            assertFailsWith<ApiException> { service.linkTasks(second.id, LinkTasksCommand(first.id, TaskLinkType.RELATES_TO), manager) }

        assertEquals(TaskError.LINK_EXISTS, error.error)
    }

    @Test
    fun `a task is not linked to itself`() {
        val error =
            assertFailsWith<ApiException> { service.linkTasks(first.id, LinkTasksCommand(first.id, TaskLinkType.BLOCKS), manager) }

        assertEquals(TaskError.LINK_NOT_ALLOWED, error.error)
    }
}
