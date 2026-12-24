package com.vertyll.veds.projectmanagement.task.application.port.inbound.command

import com.vertyll.veds.projectmanagement.task.application.command.LinkTasksCommand
import java.util.UUID

interface TaskLinkCommandUseCase {
    fun linkTasks(
        sourceTaskId: UUID,
        command: LinkTasksCommand,
        actorId: UUID,
    )

    fun unlinkTasks(
        linkId: UUID,
        actorId: UUID,
    )
}
