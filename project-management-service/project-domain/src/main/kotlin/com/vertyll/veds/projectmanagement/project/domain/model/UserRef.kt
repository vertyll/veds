package com.vertyll.veds.projectmanagement.project.domain.model

import java.time.Instant
import java.util.UUID

data class UserRef(
    val userId: UUID,
    val email: String,
    val firstName: String? = null,
    val lastName: String? = null,
    val avatarFileId: UUID? = null,
    /** The version of the user in iam-service this was built from; `null` when known from a token only. */
    val version: Long? = null,
    val updatedAt: Instant = Instant.now(),
) {
    val displayName: String
        get() = listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { email }
}
