@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.domain.model

import org.junit.jupiter.api.Test
import kotlin.test.assertFailsWith
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

internal class TaskPlanTest {
    private val id = Uuid.generateV7().toJavaUuid()

    @Test
    fun `an epic belongs to no other epic and to no sprint`() {
        assertFailsWith<IllegalArgumentException> { TaskPlan(type = TaskType.EPIC, epicId = id) }
        assertFailsWith<IllegalArgumentException> { TaskPlan(type = TaskType.EPIC, sprintId = id) }
    }

    @Test
    fun `an estimate is not negative`() {
        assertFailsWith<IllegalArgumentException> { TaskPlan(storyPoints = -1) }
        assertFailsWith<IllegalArgumentException> { TaskPlan(estimateMinutes = -1) }
    }
}
