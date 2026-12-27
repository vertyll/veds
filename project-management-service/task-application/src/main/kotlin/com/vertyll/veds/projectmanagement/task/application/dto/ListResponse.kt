package com.vertyll.veds.projectmanagement.task.application.dto

/** A whole list, under the same name as in a page, so that it can be paged without breaking a client. */
data class ListResponse<T>(
    val items: List<T>,
)
