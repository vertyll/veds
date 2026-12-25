package com.vertyll.veds.projectmanagement.project.domain.error

import com.vertyll.veds.sharederror.DomainError
import com.vertyll.veds.sharederror.ErrorKind

enum class ProjectError(
    override val key: String,
    override val kind: ErrorKind,
) : DomainError {
    PROJECT_NOT_FOUND("project.notFound", ErrorKind.NOT_FOUND),
    PROJECT_ACCESS_DENIED("project.accessDenied", ErrorKind.ACCESS_DENIED),
    PROJECT_ARCHIVED("project.archived", ErrorKind.CONFLICT),

    TYPE_NOT_FOUND("project.type.notFound", ErrorKind.NOT_FOUND),

    ROLE_NOT_FOUND("project.role.notFound", ErrorKind.NOT_FOUND),
    ROLE_NOT_CONFIGURED("project.role.notConfigured", ErrorKind.MISCONFIGURED),

    CATEGORY_NOT_FOUND("project.category.notFound", ErrorKind.NOT_FOUND),
    STATUS_NOT_FOUND("project.status.notFound", ErrorKind.NOT_FOUND),
    STATUS_ORDER_INCOMPLETE("project.status.orderIncomplete", ErrorKind.INVALID),

    MEMBER_NOT_FOUND("project.member.notFound", ErrorKind.NOT_FOUND),
    MEMBER_ALREADY_JOINED("project.member.alreadyJoined", ErrorKind.CONFLICT),
    MEMBER_OWNER_IMMUTABLE("project.member.ownerImmutable", ErrorKind.CONFLICT),

    INVITATION_NOT_FOUND("project.invitation.notFound", ErrorKind.NOT_FOUND),
    INVITATION_NOT_PENDING("project.invitation.notPending", ErrorKind.CONFLICT),
    INVITATION_EXPIRED("project.invitation.expired", ErrorKind.GONE),
    INVITATION_ALREADY_SENT("project.invitation.alreadySent", ErrorKind.CONFLICT),
    INVITATION_NOT_ADDRESSED_TO_CALLER("project.invitation.notAddressedToCaller", ErrorKind.ACCESS_DENIED),

    TRANSLATION_MISSING("project.translation.missing", ErrorKind.INVALID),

    VERSION_MISMATCH("common.versionMismatch", ErrorKind.PRECONDITION_FAILED),
    LANGUAGE_NOT_SUPPORTED("common.languageNotSupported", ErrorKind.INVALID),
    TOKEN_CLAIM_MISSING("common.tokenClaimMissing", ErrorKind.ACCESS_DENIED),
}
