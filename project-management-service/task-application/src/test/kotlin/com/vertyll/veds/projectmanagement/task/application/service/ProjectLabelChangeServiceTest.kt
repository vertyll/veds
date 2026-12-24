@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.application.service

import com.vertyll.veds.projectmanagement.task.application.InMemoryTaskRepository
import com.vertyll.veds.projectmanagement.task.application.task
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class ProjectLabelChangeServiceTest {
    private val tasks = InMemoryTaskRepository()
    private val service = ProjectLabelChangeService(tasks)

    private val projectId = Uuid.generateV7().toJavaUuid()
    private val removed = Uuid.generateV7().toJavaUuid()
    private val kept = Uuid.generateV7().toJavaUuid()

    @Test
    fun `a removed status is cleared from the tasks in it and from no other`() {
        val inRemoved = task(projectId).moveTo(removed).also { tasks.given(it) }
        val inKept = task(projectId).moveTo(kept).also { tasks.given(it) }

        service.statusRemoved(removed)

        assertNull(tasks.findById(inRemoved.id)!!.statusId)
        assertEquals(inKept, tasks.findById(inKept.id))
    }

    @Test
    fun `the tasks in a status that comes to stand for finished work are completed, and opened again after`() {
        val inStatus = task(projectId).moveTo(kept).also { tasks.given(it) }

        service.statusCompletionChanged(kept, completed = true)
        assertNotNull(tasks.findById(inStatus.id)!!.completedAt)

        service.statusCompletionChanged(kept, completed = false)
        assertNull(tasks.findById(inStatus.id)!!.completedAt)
    }

    @Test
    fun `a removed category leaves a task its other categories`() {
        val both = task(projectId).categoriseAs(setOf(removed, kept)).also { tasks.given(it) }
        val onlyKept = task(projectId).categoriseAs(setOf(kept)).also { tasks.given(it) }

        service.categoryRemoved(removed)

        assertEquals(setOf(kept), tasks.findById(both.id)!!.categoryIds)
        assertEquals(onlyKept, tasks.findById(onlyKept.id))
    }
}
