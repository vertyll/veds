package com.vertyll.veds.projectmanagement.task.domain.model

import java.util.UUID

data class ProjectMembershipRef(
    val projectId: UUID,
    val userId: UUID,
    val roleCode: String,
)
