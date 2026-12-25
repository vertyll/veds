package com.vertyll.veds.projectmanagement.project.application.dto

/** A whole list, under the same name as in [PagedResponse], so that it can be paged without breaking a client. */
data class ListResponse<T>(
    val items: List<T>,
)
