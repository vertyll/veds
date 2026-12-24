package com.vertyll.veds.projectmanagement.task.domain.model

import java.util.UUID

data class ProjectRef(
    val projectId: UUID,
    val name: String,
    val isActive: Boolean = true,
    val hiddenWorkLogEnabled: Boolean = false,
    val workLogDescriptionRequired: Boolean = false,
)
