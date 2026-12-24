package com.vertyll.veds.projectmanagement.task.application.port.inbound.command

import com.vertyll.veds.projectmanagement.task.application.command.CompleteSprintCommand
import com.vertyll.veds.projectmanagement.task.application.command.DescribeSprintCommand
import com.vertyll.veds.projectmanagement.task.application.command.StartSprintCommand
import com.vertyll.veds.projectmanagement.task.application.dto.SprintResponse
import java.util.UUID

interface SprintCommandUseCase {
    fun createSprint(
        projectId: UUID,
        command: DescribeSprintCommand,
        actorId: UUID,
    ): SprintResponse

    fun updateSprint(
        sprintId: UUID,
        command: DescribeSprintCommand,
        actorId: UUID,
        version: Long? = null,
    ): SprintResponse

    fun startSprint(
        sprintId: UUID,
        command: StartSprintCommand,
        actorId: UUID,
    ): SprintResponse

    fun completeSprint(
        sprintId: UUID,
        command: CompleteSprintCommand,
        actorId: UUID,
    ): SprintResponse

    fun deleteSprint(
        sprintId: UUID,
        actorId: UUID,
    )
}
