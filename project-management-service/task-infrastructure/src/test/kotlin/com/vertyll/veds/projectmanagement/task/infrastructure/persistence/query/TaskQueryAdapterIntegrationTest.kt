@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.task.application.dto.TaskCategoryView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskStatusView
import com.vertyll.veds.projectmanagement.task.application.port.outbound.TaskQueryPort
import com.vertyll.veds.projectmanagement.task.domain.model.CommentVisibility
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.Sprint
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskRank
import com.vertyll.veds.projectmanagement.task.domain.model.TaskReader
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSearchCriteria
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSortField
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSortOrder
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogVisibility
import com.vertyll.veds.projectmanagement.task.domain.repository.SprintRepository
import com.vertyll.veds.projectmanagement.task.domain.repository.TaskRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.IntegrationTestBase
import com.vertyll.veds.projectmanagement.task.infrastructure.ProjectSeed
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskCommentJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.TaskJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity.WorkLogEntryJpaEntity
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.TaskCommentJpaRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.TaskJpaRepository
import com.vertyll.veds.projectmanagement.task.infrastructure.persistence.repository.WorkLogEntryJpaRepository
import com.vertyll.veds.sharedpaging.PageCursor
import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.sharedpaging.PageResult
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

@Suppress("LongParameterList")
internal class TaskQueryAdapterIntegrationTest(
    private val taskQueries: TaskQueryPort,
    private val tasks: TaskJpaRepository,
    private val seed: ProjectSeed,
    private val comments: TaskCommentJpaRepository,
    private val workLog: WorkLogEntryJpaRepository,
    private val sprints: SprintRepository,
    private val repository: TaskRepository,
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
                TaskSearchCriteria(
                    projectId = projectId,
                    reader = TaskReader(assigneeId, seesRestricted = false, seesTeamComments = false),
                ),
                PageRequest(limit = 25),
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
                    TaskSearchCriteria(
                        projectId = projectId,
                        reader = TaskReader(assigneeId, seesRestricted = false, seesTeamComments = false),
                    ),
                    PageRequest(limit = 25),
                    LanguageTag("pl"),
                ).content
                .single()

        assertEquals(TaskStatusView(id = statusId, name = "Doing", language = "en", color = "#0000ff"), card.status)
        assertEquals(
            listOf(TaskCategoryView(id = categoryId, name = "Bug", language = "en", color = "#ff0000")),
            card.categories,
        )
    }

    @Test
    fun `an author the directory does not know yet is shown by id`() {
        val author = Uuid.generateV7().toJavaUuid()
        val taskId = savedTask()
        comments.save(
            TaskCommentJpaEntity(
                id = Uuid.generateV7().toJavaUuid(),
                taskId = taskId,
                authorId = author,
                content = "First!",
                visibility = CommentVisibility.PROJECT,
            ),
        )
        logged(taskId, author, minutes = 30)

        val comment = taskQueries.findComments(taskId, TaskReader(author, seesRestricted = false, seesTeamComments = false)).single()
        val entry =
            taskQueries
                .findWorkLog(
                    taskId,
                    author,
                    readsHidden = false,
                    visibility = WorkLogVisibility.ALL,
                    pageRequest = PageRequest(limit = 25, counted = true),
                ).entries.content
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
            workDate = LocalDate.parse("2026-01-01"),
            hidden = hidden,
        ),
    )

    @Test
    fun `a comment names its author from the user directory`() {
        val author = Uuid.generateV7().toJavaUuid()
        seed.user(author, "author@example.com", firstName = "Ada", lastName = "Lovelace")
        val taskId = savedTask()
        comments.save(
            TaskCommentJpaEntity(
                id = Uuid.generateV7().toJavaUuid(),
                taskId = taskId,
                authorId = author,
                content = "Looks good",
                visibility = CommentVisibility.PROJECT,
            ),
        )

        val found = taskQueries.findComments(taskId, TaskReader(author, seesRestricted = false, seesTeamComments = false)).single()

        assertEquals("Looks good", found.content)
        assertEquals("Ada Lovelace", found.author.displayName)
    }

    @Test
    fun `a comment for the team is listed and counted only for its author and those who may read it`() {
        val author = Uuid.generateV7().toJavaUuid()
        val taskId = savedTask()
        comments.save(
            TaskCommentJpaEntity(
                id = Uuid.generateV7().toJavaUuid(),
                taskId = taskId,
                authorId = author,
                content = "For us only",
                visibility = CommentVisibility.TEAM,
            ),
        )
        val outsider = TaskReader(Uuid.generateV7().toJavaUuid(), seesRestricted = true, seesTeamComments = false)
        val teammate = outsider.copy(seesTeamComments = true)

        val seen =
            listOf(outsider, teammate, outsider.copy(userId = author)).map { reader ->
                val listed =
                    taskQueries.searchTasks(
                        TaskSearchCriteria(projectId = projectId, reader = reader),
                        PageRequest(limit = 25),
                        LanguageTag("en"),
                    )
                taskQueries.findComments(taskId, reader).size to listed.content.single { it.id == taskId }.commentCount
            }

        assertEquals(listOf(0 to 0, 1 to 1, 1 to 1), seen)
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
                pageRequest = PageRequest(limit = 25, counted = true),
            )

        assertEquals(2, page.entries.totalElements)
        assertEquals(Duration.ofMinutes(75), page.totalDuration)
        assertEquals(
            setOf(30L, 45L),
            page.entries.content
                .map { it.duration.toMinutes() }
                .toSet(),
        )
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
                pageRequest = PageRequest(limit = 25, counted = true),
            )

        assertEquals(1, page.entries.totalElements)
        assertEquals(Duration.ofMinutes(60), page.totalDuration)
        assertEquals(
            true,
            page.entries.content
                .single()
                .hidden,
        )
    }

    private fun planned(
        number: Int,
        name: String,
        change: TaskJpaEntity.() -> Unit = {},
    ): UUID =
        tasks
            .save(
                TaskJpaEntity(
                    id = Uuid.generateV7().toJavaUuid(),
                    projectId = projectId,
                    number = number,
                    name = name,
                    createdBy = assigneeId,
                    rank = number.toLong(),
                ).apply(change),
            ).id

    private fun namesFound(
        reader: UUID = assigneeId,
        sees: (TaskSearchCriteria) -> TaskSearchCriteria = { it },
    ) = taskQueries
        .searchTasks(
            sees(
                TaskSearchCriteria(
                    projectId = projectId,
                    reader = TaskReader(reader, seesRestricted = false, seesTeamComments = false),
                    sort = listOf(TaskSortOrder(TaskSortField.RANK)),
                ),
            ),
            PageRequest(limit = 25),
            LanguageTag("en"),
        ).content
        .map { it.name }

    @Test
    fun `tasks are found by epic, type, sprint and completion, in their order`() {
        val sprint = sprints.save(Sprint.create(projectId, "Sprint 1", goal = null, startDate = null, endDate = null)).id
        val epic = planned(1, "Epic") { type = TaskType.EPIC }
        planned(3, "Later") { epicId = epic }
        planned(2, "Sooner") {
            epicId = epic
            sprintId = sprint
        }
        planned(4, "Long done") { completedAt = Instant.parse("2020-01-01T00:00:00Z") }

        assertEquals(listOf("Epic", "Sooner", "Later", "Long done"), namesFound())
        assertEquals(listOf("Sooner", "Later"), namesFound { it.copy(epicId = epic) })
        assertEquals(listOf("Epic"), namesFound { it.copy(type = TaskType.EPIC) })
        assertEquals(listOf("Sooner"), namesFound { it.copy(sprintId = sprint) })
        assertEquals(
            listOf("Epic", "Later"),
            namesFound { it.copy(unplanned = true, completedSince = Instant.parse("2025-01-01T00:00:00Z")) },
        )
    }

    @Test
    fun `the highest priority comes first, not the last letter`() {
        planned(1, "Medium") { priority = TaskPriority.MEDIUM }
        planned(2, "High") { priority = TaskPriority.HIGH }
        planned(3, "Low") { priority = TaskPriority.LOW }

        assertEquals(
            listOf("High", "Medium", "Low"),
            namesFound {
                it.copy(sort = listOf(TaskSortOrder(TaskSortField.PRIORITY, descending = true), TaskSortOrder(TaskSortField.NAME)))
            },
        )
    }

    @Test
    fun `a task restricted to a role is listed only for those who may see it`() {
        planned(1, "Restricted") { accessRoleId = Uuid.generateV7().toJavaUuid() }

        assertEquals(listOf("Restricted"), namesFound())
        assertEquals(emptyList(), namesFound(reader = Uuid.generateV7().toJavaUuid()))
    }

    @Test
    fun `an epic is named only to those who may see it`() {
        val epic =
            planned(1, "Restricted") {
                type = TaskType.EPIC
                accessRoleId = Uuid.generateV7().toJavaUuid()
            }
        val outsider = TaskReader(Uuid.generateV7().toJavaUuid(), seesRestricted = false, seesTeamComments = false)

        assertEquals(emptyList(), taskQueries.findReferences(setOf(epic), outsider))
        assertEquals(listOf(epic), taskQueries.findReferences(setOf(epic), outsider.copy(seesRestricted = true)).map { it.id })
    }

    @Test
    @Transactional
    fun `the ranks are spread again in the order they had`() {
        val second = planned(2, "Second")
        val first = planned(1, "First")

        repository.respaceRanks(projectId)

        assertEquals(TaskRank.STEP, repository.findById(first)?.rank)
        assertEquals(2 * TaskRank.STEP, repository.findById(second)?.rank)
        assertEquals(TaskRank.STEP, repository.highestRankBelow(projectId, 2 * TaskRank.STEP))
    }

    private fun <T> readForwardAndBackward(read: (PageRequest) -> PageResult<T>): Pair<List<T>, List<T>> {
        val there = generateSequence(read(PageRequest(limit = 2))) { page -> page.next?.let { read(PageRequest(it, limit = 2)) } }
        val back =
            generateSequence(read(PageRequest(PageCursor.LAST, limit = 2))) { page ->
                page.prev?.let { read(PageRequest(it, limit = 2)) }
            }
        return there.flatMap { it.content }.toList() to back.fold(emptyList()) { after, page -> page.content + after }
    }

    @Test
    fun `every order is the same page by page as at once, both ways`() {
        planned(1, "Beta") { priority = TaskPriority.HIGH }
        planned(2, "Alpha") { dueDate = LocalDate.parse("2026-02-01") }
        planned(3, "Beta") { dueDate = LocalDate.parse("2026-01-01") }
        planned(4, "alpha") { priority = TaskPriority.LOW }
        planned(5, "Gamma") { dueDate = LocalDate.parse("2026-01-01") }

        for (order in TaskSortField.entries.flatMap { listOf(TaskSortOrder(it), TaskSortOrder(it, descending = true)) }) {
            val criteria =
                TaskSearchCriteria(
                    projectId = projectId,
                    reader = TaskReader(assigneeId, seesRestricted = false, seesTeamComments = false),
                    sort = listOf(order),
                )
            val atOnce = taskQueries.searchTasks(criteria, PageRequest(limit = 10), LanguageTag("en")).content.map { it.number }

            val (there, back) = readForwardAndBackward { taskQueries.searchTasks(criteria, it, LanguageTag("en")) }

            assertEquals(5, atOnce.size)
            assertEquals(atOnce, there.map { it.number }, "$order")
            assertEquals(atOnce, back.map { it.number }, "$order")
            if (order.field == TaskSortField.DUE_DATE) assertEquals(setOf(1, 4), atOnce.takeLast(2).toSet(), "$order")
        }
    }

    @Test
    fun `the tasks of a person come page by page, the ones due first ahead`() {
        val assigned: TaskJpaEntity.() -> Unit = { assigneeIds = mutableSetOf(assigneeId) }
        planned(1, "Some day", assigned)
        planned(2, "Later") {
            assigned()
            dueDate = LocalDate.parse("2026-02-01")
        }
        planned(3, "Sooner") {
            assigned()
            dueDate = LocalDate.parse("2026-01-01")
        }

        val (there, back) = readForwardAndBackward { taskQueries.findOpenTasksOf(assigneeId, setOf(projectId), it) }

        assertEquals(listOf("Sooner", "Later", "Some day"), there.map { it.task.reference.name })
        assertEquals(there, back)
    }

    @Test
    fun `a work log comes page by page`() {
        val author = Uuid.generateV7().toJavaUuid()
        val taskId = savedTask()
        repeat(5) { logged(taskId, author, minutes = it + 1) }

        val (there, back) =
            readForwardAndBackward {
                taskQueries.findWorkLog(taskId, author, readsHidden = true, visibility = WorkLogVisibility.ALL, pageRequest = it).entries
            }

        assertEquals(setOf(1L, 2L, 3L, 4L, 5L), there.map { it.duration.toMinutes() }.toSet())
        assertEquals(5, there.size)
        assertEquals(there, back)
    }
}
