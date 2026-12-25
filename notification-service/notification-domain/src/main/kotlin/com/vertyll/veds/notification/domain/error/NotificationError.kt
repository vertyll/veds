package com.vertyll.veds.notification.domain.error

import com.vertyll.veds.sharederror.DomainError
import com.vertyll.veds.sharederror.ErrorKind

enum class NotificationError(
    override val key: String,
    override val kind: ErrorKind,
) : DomainError {
    NOTIFICATION_NOT_FOUND("notification.notFound", ErrorKind.NOT_FOUND),

    VERSION_MISMATCH("common.versionMismatch", ErrorKind.PRECONDITION_FAILED),
    TOKEN_CLAIM_MISSING("common.tokenClaimMissing", ErrorKind.ACCESS_DENIED),
}
