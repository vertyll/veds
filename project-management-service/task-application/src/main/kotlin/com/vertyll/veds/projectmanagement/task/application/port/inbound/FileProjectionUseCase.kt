package com.vertyll.veds.projectmanagement.task.application.port.inbound

import java.util.UUID

fun interface FileProjectionUseCase {
    fun fileDeleted(fileId: UUID)
}
