package com.vertyll.veds.file.domain.error

import com.vertyll.veds.sharederror.DomainError
import com.vertyll.veds.sharederror.ErrorKind

enum class FileError(
    override val key: String,
    override val kind: ErrorKind,
) : DomainError {
    FILE_NOT_FOUND("file.notFound", ErrorKind.NOT_FOUND),
    FILE_NOT_AVAILABLE("file.notAvailable", ErrorKind.CONFLICT),

    CONTENT_TYPE_NOT_ALLOWED("file.contentTypeNotAllowed", ErrorKind.INVALID),
    FILE_TOO_LARGE("file.tooLarge", ErrorKind.INVALID),
    UPLOAD_NOT_PENDING("file.uploadNotPending", ErrorKind.CONFLICT),
    OBJECT_MISSING_IN_STORAGE("file.objectMissingInStorage", ErrorKind.CONFLICT),
    TOKEN_CLAIM_MISSING("common.tokenClaimMissing", ErrorKind.ACCESS_DENIED),
}
