package com.vertyll.veds.projectmanagement.task.application.dto

import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogEntry
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class WorkLogEntryResponse(
    val id: UUID,
    val task: ObjectReference,
    val author: TaskUserView,
    val duration: Duration,
    val workDate: LocalDate,
    val description: String?,
    val hidden: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long?,
) {
    companion object {
        fun from(
            entry: WorkLogEntry,
            author: TaskUserView,
        ): WorkLogEntryResponse =
            WorkLogEntryResponse(
                id = entry.id,
                task = ObjectReference(entry.taskId),
                author = author,
                duration = Duration.ofMinutes(entry.minutes.toLong()),
                workDate = entry.workDate,
                description = entry.description,
                hidden = entry.hidden,
                createdAt = entry.createdAt,
                updatedAt = entry.updatedAt,
                version = entry.version,
            )
    }
}
