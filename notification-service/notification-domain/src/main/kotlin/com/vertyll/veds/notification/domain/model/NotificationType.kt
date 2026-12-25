package com.vertyll.veds.notification.domain.model

enum class NotificationType(
    val key: String,
) {
    PROJECT_INVITATION("notification.projectInvitation"),
    PROJECT_MEMBER_JOINED("notification.projectMemberJoined"),
    TASK_CREATED("notification.taskCreated"),
    TASK_ASSIGNED("notification.taskAssigned"),
    TASK_STATUS_CHANGED("notification.taskStatusChanged"),
    TASK_COMMENT_ADDED("notification.taskCommentAdded"),
}
