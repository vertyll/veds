package com.vertyll.veds.projectmanagement.task.domain.model

import java.util.UUID

data class UserRef(
    val userId: UUID,
    val email: String,
    val firstName: String? = null,
    val lastName: String? = null,
    val avatarFileId: UUID? = null,
) {
    val displayName: String
        get() = listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { email }
}
