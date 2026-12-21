package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.repository

import java.util.UUID

internal interface ProjectMemberCountProjection {
    val projectId: UUID
    val memberCount: Long
}
