package com.vertyll.veds.projectmanagement.project.application.dto

import java.util.UUID

/** The person a membership belongs to. */
data class ProjectMemberUserResponse(
    val id: UUID,
    val email: String,
    val displayName: String,
    val avatar: ObjectReference?,
)
