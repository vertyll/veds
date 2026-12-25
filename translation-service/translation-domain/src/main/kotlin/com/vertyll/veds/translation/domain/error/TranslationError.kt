package com.vertyll.veds.translation.domain.error

import com.vertyll.veds.sharederror.DomainError
import com.vertyll.veds.sharederror.ErrorKind

enum class TranslationError(
    override val key: String,
    override val kind: ErrorKind,
) : DomainError {
    KEY_NOT_FOUND("translation.key.notFound", ErrorKind.NOT_FOUND),
    KEY_LOCKED("translation.key.locked", ErrorKind.CONFLICT),
    KEY_OWNED_BY_ANOTHER_SERVICE("translation.key.ownedByAnotherService", ErrorKind.CONFLICT),

    LANGUAGE_NOT_FOUND("translation.language.notFound", ErrorKind.NOT_FOUND),

    VALUE_NOT_FOUND("translation.value.notFound", ErrorKind.NOT_FOUND),
    INVALID_ICU_PATTERN("translation.value.invalidIcuPattern", ErrorKind.INVALID),
    VALUE_REQUIRED("validation.translation.valueRequired", ErrorKind.INVALID),
    UNKNOWN_ARGUMENTS("translation.value.unknownArguments", ErrorKind.INVALID),

    IMPORT_MALFORMED("translation.import.malformed", ErrorKind.INVALID),
    IMPORT_WRONG_COLUMNS("translation.import.wrongColumns", ErrorKind.INVALID),
    IMPORT_DUPLICATE_KEY("translation.import.duplicateKey", ErrorKind.INVALID),
    IMPORT_REJECTED("translation.import.rejected", ErrorKind.INVALID),

    VERSION_MISMATCH("common.versionMismatch", ErrorKind.PRECONDITION_FAILED),
    TOKEN_CLAIM_MISSING("common.tokenClaimMissing", ErrorKind.ACCESS_DENIED),
}
