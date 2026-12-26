package com.vertyll.veds.notification.domain.repository

import com.vertyll.veds.notification.domain.model.RecipientRef
import java.util.UUID

interface RecipientDirectoryRepository {
    /** Keeps [recipient] unless a newer version of the user is already known. */
    fun save(recipient: RecipientRef)

    fun findById(userId: UUID): RecipientRef?

    fun findByEmail(email: String): RecipientRef?
}
