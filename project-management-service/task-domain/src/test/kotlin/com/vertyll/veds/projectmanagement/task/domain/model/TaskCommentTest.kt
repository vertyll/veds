@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.domain.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

class TaskCommentTest {
    private val author = Uuid.generateV7().toJavaUuid()
    private val someoneElse = Uuid.generateV7().toJavaUuid()

    private fun comment() =
        TaskComment
            .create(
                taskId = Uuid.generateV7().toJavaUuid(),
                authorId = author,
                content = "Looks good",
                visibility = CommentVisibility.PROJECT,
            )

    @Test
    fun `a new one does not look edited`() {
        val comment = comment()

        assertEquals(comment.createdAt, comment.updatedAt)
    }

    @Test
    fun `the author may edit`() {
        val edited = comment().editedBy(author, "Looks better", emptySet())

        assertEquals("Looks better", edited.content)
    }

    @Test
    fun `nobody else may edit, even a manager`() {
        assertFailsWith<IllegalStateException> { comment().editedBy(someoneElse, "Hijacked", emptySet()) }
    }

    @Test
    fun `rejects blank content`() {
        assertFailsWith<IllegalArgumentException> {
            TaskComment
                .create(taskId = Uuid.generateV7().toJavaUuid(), authorId = author, content = "   ", visibility = CommentVisibility.PROJECT)
        }
    }

    @Test
    fun `one for the team is read by its author and by those who may`() {
        val comment = comment().copy(visibility = CommentVisibility.TEAM)

        assertTrue(comment.isReadableBy(author, seesTeamComments = false))
        assertTrue(comment.isReadableBy(someoneElse, seesTeamComments = true))
        assertFalse(comment.isReadableBy(someoneElse, seesTeamComments = false))
    }

    @Test
    fun `recognises its author`() {
        assertTrue(comment().isAuthoredBy(author))
    }
}
