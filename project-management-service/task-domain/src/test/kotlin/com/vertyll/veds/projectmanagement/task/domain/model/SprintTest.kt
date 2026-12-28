@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.domain.model

import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class SprintTest {
    private val planned = Sprint.create(Uuid.generateV7().toJavaUuid(), "Sprint 1", goal = null, startDate = null, endDate = null)
    private val monday = LocalDate.parse("2026-01-05")
    private val outcome = SprintOutcome(totalTasks = 1, completedTasks = 1, totalPoints = 2, completedPoints = 2)

    @Test
    fun `a sprint is planned, started and completed, in that order`() {
        assertFailsWith<IllegalStateException> { planned.complete(outcome) }

        val active = planned.start(monday, monday.plusDays(11), points = 2)
        assertTrue(active.isActive)
        assertFailsWith<IllegalStateException> { active.start(monday, monday, points = 0) }

        assertTrue(active.complete(outcome).isCompleted)
    }

    @Test
    fun `a sprint does not end before it starts`() {
        assertFailsWith<IllegalArgumentException> { planned.start(monday, monday.minusDays(1), points = 0) }
    }
}
