package com.vertyll.veds.projectmanagement.task.domain.error

import com.vertyll.veds.sharederror.DomainError
import com.vertyll.veds.sharederror.ErrorKind

enum class TaskError(
    override val key: String,
    override val kind: ErrorKind,
) : DomainError {
    TASK_NOT_FOUND("task.notFound", ErrorKind.NOT_FOUND),
    TASK_ARCHIVED("task.archived", ErrorKind.CONFLICT),
    TASK_ACCESS_DENIED("task.accessDenied", ErrorKind.ACCESS_DENIED),

    COMMENT_NOT_FOUND("task.comment.notFound", ErrorKind.NOT_FOUND),
    COMMENT_NOT_AUTHORED_BY_CALLER("task.comment.notAuthoredByCaller", ErrorKind.ACCESS_DENIED),

    WORK_LOG_NOT_FOUND("task.workLog.notFound", ErrorKind.NOT_FOUND),
    WORK_LOG_DESCRIPTION_REQUIRED("task.workLog.descriptionRequired", ErrorKind.INVALID),
    WORK_LOG_NOT_AUTHORED_BY_CALLER("task.workLog.notAuthoredByCaller", ErrorKind.ACCESS_DENIED),

    PROJECT_NOT_KNOWN("task.project.notKnown", ErrorKind.NOT_FOUND),
    PROJECT_ARCHIVED("task.project.archived", ErrorKind.CONFLICT),
    STATUS_NOT_IN_PROJECT("task.status.notInProject", ErrorKind.INVALID),
    CATEGORY_NOT_IN_PROJECT("task.category.notInProject", ErrorKind.INVALID),
    ASSIGNEE_NOT_A_MEMBER("task.assignee.notAMember", ErrorKind.INVALID),
    EPIC_NOT_IN_PROJECT("task.epic.notInProject", ErrorKind.INVALID),
    EPIC_STANDS_ALONE("task.epic.standsAlone", ErrorKind.INVALID),
    SPRINT_NOT_FOUND("task.sprint.notFound", ErrorKind.NOT_FOUND),
    SPRINT_NOT_IN_PROJECT("task.sprint.notInProject", ErrorKind.INVALID),
    SPRINT_DATES_OUT_OF_ORDER("task.sprint.datesOutOfOrder", ErrorKind.INVALID),
    SPRINT_CLOSED("task.sprint.closed", ErrorKind.CONFLICT),
    SPRINT_NOT_PLANNED("task.sprint.notPlanned", ErrorKind.CONFLICT),
    SPRINT_NOT_ACTIVE("task.sprint.notActive", ErrorKind.CONFLICT),
    SPRINT_ALREADY_ACTIVE("task.sprint.alreadyActive", ErrorKind.CONFLICT),
    LINK_NOT_FOUND("task.link.notFound", ErrorKind.NOT_FOUND),
    LINK_NOT_ALLOWED("task.link.notAllowed", ErrorKind.INVALID),
    LINK_EXISTS("task.link.exists", ErrorKind.CONFLICT),
    INVALID_WORK_LOG_VISIBILITY("task.workLog.invalidVisibility", ErrorKind.INVALID),

    VERSION_MISMATCH("common.versionMismatch", ErrorKind.PRECONDITION_FAILED),
    TOKEN_CLAIM_MISSING("common.tokenClaimMissing", ErrorKind.ACCESS_DENIED),
}
