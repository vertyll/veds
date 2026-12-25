package com.vertyll.veds.projectmanagement.task.application.dto

import java.util.UUID

data class TaskUserView(
    val id: UUID,
    val displayName: String,
    val avatar: ObjectReference?,
)
