@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.task.application.dto.TaskCategoryView
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskQueryPort
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSearchCriteria
import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogVisibility
import com.vertyll.veds.projectmanagement.task.infrastructure.IntegrationTestBase
import com.vertyll.veds.projectmanagement.task.infrastructure.ProjectSeed
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskCommentJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.WorkLogEntryJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.TaskCommentJpaRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.TaskJpaRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.WorkLogEntryJpaRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class TaskQueryAdapterIntegrationTest(
    private val taskQueries: TaskQueryPort,
    private val tasks: TaskJpaRepository,
    private val seed: ProjectSeed,
    private val comments: TaskCommentJpaRepository,
    private val workLog: WorkLogEntryJpaRepository,
) : IntegrationTestBase() {
    private lateinit var projectId: UUID
    private val assigneeId: UUID = Uuid.generateV7().toJavaUuid()

    @BeforeEach
    fun seedTheProject() {
        projectId = seed.project(ownerId = assigneeId)
    }

    @Test
    fun `a task list resolves its assignees from the user directory`() {
        seed.user(assigneeId, "assignee@example.com", firstName = "Ada", lastName = "Lovelace")
        tasks.save(
            TaskJpaEntity(
                id = Uuid.generateV7().toJavaUuid(),
                projectId = projectId,
                number = 1,
                name = "assigned task",
                createdBy = assigneeId,
                assigneeIds = mutableSetOf(assigneeId),
            ),
        )

        val page =
            taskQueries.searchTasks(
                TaskSearchCriteria(projectId = projectId),
                PageRequest(page = 0, size = 25),
                LanguageTag("pl"),
            )

        assertEquals(1, page.content.size)
        assertEquals(
            listOf("Ada Lovelace"),
            page.content
                .single()
                .assignees
                .map { it.displayName },
        )
    }

    @Test
    fun `a board card names its status and categories, in the language written when the one asked for is missing`() {
        val statusId = seed.status(projectId, "Doing", color = "#0000ff")
        val categoryId = seed.category(projectId, "Bug", color = "#ff0000")
        tasks.save(
            TaskJpaEntity(
                id = Uuid.generateV7().toJavaUuid(),
                projectId = projectId,
                number = 1,
                name = "labeled task",
                createdBy = assigneeId,
                statusId = statusId,
                categoryIds = mutableSetOf(categoryId),
            ),
        )

        val card =
            taskQueries
                .searchTasks(
                    TaskSearchCriteria(projectId = projectId),
                    PageRequest(page = 0, size = 25),
                    LanguageTag("pl"),
                ).content
                .single()

        assertEquals("Doing", card.statusName)
        assertEquals("#0000ff", card.statusColor)
        assertEquals(
            listOf(TaskCategoryView(id = categoryId, name = "Bug", nameLanguage = "en", color = "#ff0000")),
            card.categories,
        )
    }

    @Test
    fun `an author the directory does not know yet is shown by id`() {
        val author = Uuid.generateV7().toJavaUuid()
        val taskId = savedTask()
        comments.save(
            TaskCommentJpaEntity(id = Uuid.generateV7().toJavaUuid(), taskId = taskId, authorId = author, content = "First!"),
        )
        logged(taskId, author, minutes = 30)

        val comment = taskQueries.findComments(taskId).single()
        val entry =
            taskQueries
                .findWorkLog(
                    taskId,
                    author,
                    readsHidden = false,
                    visibility = WorkLogVisibility.ALL,
                    pageRequest = PageRequest(page = 0, size = 25),
                ).content
                .single()

        assertEquals(author.toString(), comment.author.displayName)
        assertEquals(author.toString(), entry.author.displayName)
    }

    private fun savedTask(): UUID {
        val taskId = Uuid.generateV7().toJavaUuid()
        tasks.save(
            TaskJpaEntity(
                id = taskId,
                projectId = projectId,
                number = 1,
                name = "logged task",
                createdBy = assigneeId,
            ),
        )
        return taskId
    }

    private fun logged(
        taskId: UUID,
        authorId: UUID,
        minutes: Int,
        hidden: Boolean = false,
    ) = workLog.save(
        WorkLogEntryJpaEntity(
            id = Uuid.generateV7().toJavaUuid(),
            taskId = taskId,
            authorId = authorId,
            minutes = minutes,
            workedOn = LocalDate.parse("2026-01-01"),
            hidden = hidden,
        ),
    )

    @Test
    fun `a comment names its author from the user directory`() {
        val author = Uuid.generateV7().toJavaUuid()
        seed.user(author, "author@example.com", firstName = "Ada", lastName = "Lovelace")
        val taskId = savedTask()
        comments.save(
            TaskCommentJpaEntity(id = Uuid.generateV7().toJavaUuid(), taskId = taskId, authorId = author, content = "Looks good"),
        )

        val found = taskQueries.findComments(taskId).single()

        assertEquals("Looks good", found.content)
        assertEquals("Ada Lovelace", found.author.displayName)
    }

    @Test
    fun `someone who may not read hidden entries sees the visible ones and their own`() {
        val reader = Uuid.generateV7().toJavaUuid()
        val colleague = Uuid.generateV7().toJavaUuid()
        val taskId = savedTask()
        logged(taskId, colleague, minutes = 30)
        logged(taskId, reader, minutes = 45, hidden = true)
        logged(taskId, colleague, minutes = 60, hidden = true)

        val page =
            taskQueries.findWorkLog(
                taskId,
                reader,
                readsHidden = false,
                visibility = WorkLogVisibility.ALL,
                pageRequest = PageRequest(page = 0, size = 25),
            )

        assertEquals(2, page.totalElements)
        assertEquals(75, page.totalMinutes)
        assertEquals(setOf(30, 45), page.content.map { it.minutes }.toSet())
    }

    @Test
    fun `someone who may read hidden entries can ask for only those`() {
        val reader = Uuid.generateV7().toJavaUuid()
        val taskId = savedTask()
        logged(taskId, reader, minutes = 30)
        logged(taskId, reader, minutes = 60, hidden = true)

        val page =
            taskQueries.findWorkLog(
                taskId,
                reader,
                readsHidden = true,
                visibility = WorkLogVisibility.HIDDEN,
                pageRequest = PageRequest(page = 0, size = 25),
            )

        assertEquals(1, page.totalElements)
        assertEquals(60, page.totalMinutes)
        assertEquals(true, page.content.single().hidden)
    }
}
