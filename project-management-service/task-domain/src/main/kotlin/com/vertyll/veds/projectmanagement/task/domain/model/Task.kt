@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.task.domain.model

import java.time.Instant
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

data class Task(
    val id: UUID = Uuid.generateV7().toJavaUuid(),
    val projectId: UUID,
    val number: Int,
    val name: String,
    val description: String? = null,
    val workedMinutes: Int = 0,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val plan: TaskPlan = TaskPlan(),
    val rank: Long = 0,
    val statusId: UUID? = null,
    val completedAt: Instant? = null,
    val categoryIds: Set<UUID> = emptySet(),
    val assigneeIds: Set<UUID> = emptySet(),
    val accessRoleId: UUID? = null,
    val attachmentIds: Set<UUID> = emptySet(),
    val createdBy: UUID,
    val isActive: Boolean = true,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val version: Long? = null,
) {
    val isCompleted: Boolean
        get() = completedAt != null

    init {
        require(name.isNotBlank()) { "task name must not be blank" }
        require(workedMinutes >= 0) { "worked time must not be negative" }
    }

    fun describe(
        newName: String,
        newDescription: String?,
    ): Task =
        copy(
            name = newName,
            description = newDescription,
            updatedAt = Instant.now(),
        )

    fun reprioritise(newPriority: TaskPriority): Task = copy(priority = newPriority, updatedAt = Instant.now())

    /** [completed] says whether the new status stands for finished work. */
    fun moveTo(
        newStatusId: UUID?,
        completed: Boolean = false,
    ): Task = if (statusId == newStatusId) this else copy(statusId = newStatusId, updatedAt = Instant.now()).markCompleted(completed)

    fun markCompleted(completed: Boolean): Task =
        when {
            completed == isCompleted -> this
            completed -> copy(completedAt = Instant.now())
            else -> copy(completedAt = null)
        }

    fun planAs(newPlan: TaskPlan): Task = if (plan == newPlan) this else copy(plan = newPlan, updatedAt = Instant.now())

    /** The order of a project's tasks is not an edit of the task, so its time of change stays. */
    fun rankAt(newRank: Long): Task = copy(rank = newRank)

    fun categoriseAs(newCategoryIds: Set<UUID>): Task = copy(categoryIds = newCategoryIds, updatedAt = Instant.now())

    fun withoutCategory(categoryId: UUID): Task =
        if (categoryId in categoryIds) {
            copy(categoryIds = categoryIds - categoryId, updatedAt = Instant.now())
        } else {
            this
        }

    fun assignTo(newAssigneeIds: Set<UUID>): Task = copy(assigneeIds = newAssigneeIds, updatedAt = Instant.now())

    fun restrictTo(roleId: UUID?): Task = copy(accessRoleId = roleId, updatedAt = Instant.now())

    fun withAttachments(newAttachmentIds: Set<UUID>): Task = copy(attachmentIds = newAttachmentIds, updatedAt = Instant.now())

    fun withoutAttachment(attachmentId: UUID): Task =
        if (attachmentId in attachmentIds) {
            copy(attachmentIds = attachmentIds - attachmentId, updatedAt = Instant.now())
        } else {
            this
        }

    fun withWorkedMinutes(totalMinutes: Int): Task {
        require(totalMinutes >= 0) { "worked time must not be negative" }
        return copy(workedMinutes = totalMinutes, updatedAt = Instant.now())
    }

    fun archive(): Task = copy(isActive = false, updatedAt = Instant.now())

    fun isAssignedTo(userId: UUID): Boolean = userId in assigneeIds

    fun wasCreatedBy(userId: UUID): Boolean = createdBy == userId

    companion object {
        // The factory takes every field a new task starts with; they belong to no smaller concept.
        @Suppress("LongParameterList")
        fun create(
            projectId: UUID,
            number: Int,
            name: String,
            description: String?,
            priority: TaskPriority,
            statusId: UUID?,
            categoryIds: Set<UUID>,
            assigneeIds: Set<UUID>,
            createdBy: UUID,
            accessRoleId: UUID? = null,
            attachmentIds: Set<UUID> = emptySet(),
            plan: TaskPlan = TaskPlan(),
            rank: Long = 0,
            completed: Boolean = false,
        ): Task =
            Task(
                projectId = projectId,
                number = number,
                name = name,
                description = description,
                priority = priority,
                statusId = statusId,
                categoryIds = categoryIds,
                assigneeIds = assigneeIds,
                createdBy = createdBy,
                accessRoleId = accessRoleId,
                attachmentIds = attachmentIds,
                plan = plan,
                rank = rank,
            ).markCompleted(completed)
    }
}
