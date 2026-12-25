package com.vertyll.veds.iam.domain.error

import com.vertyll.veds.sharederror.DomainError
import com.vertyll.veds.sharederror.ErrorKind

enum class IamError(
    override val key: String,
    override val kind: ErrorKind,
) : DomainError {
    USER_NOT_FOUND("iam.user.notFound", ErrorKind.NOT_FOUND),
    USER_VERSION_MISMATCH("iam.user.versionMismatch", ErrorKind.PRECONDITION_FAILED),

    USER_ALREADY_EXISTS("iam.user.alreadyExists", ErrorKind.CONFLICT),
    IDENTITY_PROVIDER_FAILED("iam.identityProvider.failed", ErrorKind.MISCONFIGURED),

    ROLE_NOT_FOUND("iam.role.notFound", ErrorKind.NOT_FOUND),
    ROLE_ALREADY_EXISTS("iam.role.alreadyExists", ErrorKind.CONFLICT),
    ROLE_IS_SYSTEM("iam.role.isSystem", ErrorKind.CONFLICT),
    ROLE_STILL_ASSIGNED("iam.role.stillAssigned", ErrorKind.CONFLICT),
    PERMISSION_NOT_FOUND("iam.permission.notFound", ErrorKind.NOT_FOUND),
    PERMISSION_OUT_OF_SCOPE("iam.permission.outOfScope", ErrorKind.INVALID),
    SCOPE_UNKNOWN("iam.scope.unknown", ErrorKind.INVALID),
    LAST_UNRESTRICTED_ROLE("iam.role.lastUnrestricted", ErrorKind.CONFLICT),
    DEFAULT_ROLE_NOT_CONFIGURED("iam.role.defaultNotConfigured", ErrorKind.MISCONFIGURED),

    VERSION_MISMATCH("common.versionMismatch", ErrorKind.PRECONDITION_FAILED),
    TOKEN_CLAIM_MISSING("common.tokenClaimMissing", ErrorKind.ACCESS_DENIED),
}
