@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.application.service.query

import com.vertyll.veds.projectmanagement.task.application.FakeReports
import com.vertyll.veds.projectmanagement.task.application.InMemoryProjectDirectory
import com.vertyll.veds.projectmanagement.task.application.InMemoryRolePermissions
import com.vertyll.veds.projectmanagement.task.application.InMemoryTaskRepository
import com.vertyll.veds.projectmanagement.task.application.dto.PersonDay
import com.vertyll.veds.projectmanagement.task.application.dto.ProjectTimeFilter
import com.vertyll.veds.projectmanagement.task.application.dto.ReportedTask
import com.vertyll.veds.projectmanagement.task.application.dto.TaskReferenceView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskUserView
import com.vertyll.veds.projectmanagement.task.application.dto.WeekFlow
import com.vertyll.veds.projectmanagement.task.application.membership
import com.vertyll.veds.projectmanagement.task.application.port.outbound.ReportQueryPort
import com.vertyll.veds.projectmanagement.task.application.projectRef
import com.vertyll.veds.projectmanagement.task.application.service.TaskAuthorizationService
import com.vertyll.veds.projectmanagement.task.application.statusRef
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.TaskPriority
import com.vertyll.veds.projectmanagement.task.domain.model.TaskType
import com.vertyll.veds.sharedpaging.PageRequest
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class ProjectReportQueryServiceTest {
    private val directory = InMemoryProjectDirectory()
    private val projectId = projectRef().also { directory.saveProject(it) }.projectId
    private val member = membership(projectId).also { directory.saveMembership(it) }.userId
    private val doing = statusRef(projectId, name = "Doing").also { directory.saveStatus(it) }
    private val ada = TaskUserView(id = member, displayName = "Ada", avatar = null)

    private fun serviceOver(reports: ReportQueryPort) =
        ProjectReportQueryService(
            reports = reports,
            projectDirectory = directory,
            authorization = TaskAuthorizationService(directory, InMemoryTaskRepository(), InMemoryRolePermissions()),
            clock = Clock.fixed(Instant.parse("2026-01-07T12:00:00Z"), ZoneOffset.UTC),
        )

    private fun reported(
        type: TaskType = TaskType.TASK,
        epicId: UUID? = null,
        points: Int = 0,
        completedAt: String? = null,
        dueDate: String? = null,
        statusId: UUID? = null,
        assignees: List<TaskUserView> = emptyList(),
    ) = ReportedTask(
        reference =
            TaskReferenceView(
                id = Uuid.generateV7().toJavaUuid(),
                number = 1,
                name = "Task",
                type = type,
                completed = completedAt != null,
            ),
        priority = TaskPriority.HIGH,
        statusId = statusId,
        epicId = epicId,
        storyPoints = points,
        estimateMinutes = 60,
        workedMinutes = 30,
        dueDate = dueDate?.let(LocalDate::parse),
        createdAt = Instant.parse("2025-12-30T10:00:00Z"),
        completedAt = completedAt?.let(Instant::parse),
        assignees = assignees,
    )

    @Test
    fun `a summary counts work, and an epic by the tasks in it`() {
        val epic = reported(type = TaskType.EPIC)
        val reports =
            FakeReports(
                listOf(
                    epic,
                    reported(epicId = epic.reference.id, points = 3, completedAt = "2026-01-06T10:00:00Z", statusId = doing.statusId),
                    reported(epicId = epic.reference.id, points = 5, dueDate = "2026-01-06", assignees = listOf(ada)),
                    reported(type = TaskType.BUG),
                ),
            )

        val summary = serviceOver(reports).getSummary(projectId, member, LanguageTag("en"))

        assertEquals(3, summary.total)
        assertEquals(1, summary.completed)
        assertEquals(1, summary.overdue)
        assertEquals(8, summary.totalPoints)
        assertEquals(listOf(null to 2, "Doing" to 1), summary.byStatus.map { it.status?.name to it.tasks })
        assertEquals(1, summary.byType[TaskType.BUG])
        assertEquals(listOf(ada to 1, null to 1), summary.byAssignee.map { it.user to it.openTasks })
        assertEquals(listOf(2 to 1), summary.epics.map { it.tasks to it.completedTasks })
        assertEquals(3, summary.epics.single().completedPoints)
    }

    @Test
    fun `the flow covers twelve weeks and puts a task in the week it was created and completed`() {
        val reports = FakeReports(listOf(reported(completedAt = "2026-01-05T00:30:00Z")))

        val weeks = serviceOver(reports).getSummary(projectId, member, LanguageTag("en")).weeks

        assertEquals(12, weeks.size)
        assertEquals(WeekFlow(LocalDate.parse("2025-12-29"), created = 1, completed = 0), weeks[10])
        assertEquals(WeekFlow(LocalDate.parse("2026-01-05"), created = 0, completed = 1), weeks[11])
    }

    @Test
    fun `the time register sums its days and hides what the reader may not see`() {
        val reports =
            FakeReports(
                days =
                    listOf(
                        PersonDay(ada, LocalDate.parse("2026-01-05"), Duration.ofMinutes(90)),
                        PersonDay(ada, LocalDate.parse("2026-01-06"), Duration.ofMinutes(30)),
                    ),
            )
        val period = ProjectTimeFilter(from = LocalDate.parse("2026-01-05"), to = LocalDate.parse("2026-01-11"))

        val workLog = serviceOver(reports).getWorkLog(projectId, member, period, PageRequest(limit = 25))

        assertEquals(Duration.ofMinutes(120), workLog.totalDuration)
        assertEquals(false, reports.readsHidden)
    }
}
