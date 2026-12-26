package com.vertyll.veds.projectmanagement.task.domain.model

data class TaskSortOrder(
    val field: TaskSortField,
    val descending: Boolean = false,
)
