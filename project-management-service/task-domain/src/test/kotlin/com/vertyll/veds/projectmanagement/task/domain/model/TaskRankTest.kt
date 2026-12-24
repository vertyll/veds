package com.vertyll.veds.projectmanagement.task.domain.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class TaskRankTest {
    @Test
    fun `a rank goes after the last one`() {
        assertEquals(TaskRank.STEP, TaskRank.after(null))
        assertEquals(TaskRank.STEP + 5, TaskRank.after(5))
    }

    @Test
    fun `a rank fits between two neighbors until no room is left`() {
        assertEquals(15, TaskRank.between(10, 20))
        assertNull(TaskRank.between(10, 11))
    }

    @Test
    fun `before the first task there is always room`() {
        assertEquals(-TaskRank.STEP, TaskRank.between(null, 0))
    }
}
