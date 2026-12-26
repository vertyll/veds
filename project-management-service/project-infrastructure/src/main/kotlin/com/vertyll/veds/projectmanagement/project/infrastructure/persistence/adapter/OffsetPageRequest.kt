package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.adapter

import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort

/** Skips any number of rows, where Spring Data counts whole pages. */
internal class OffsetPageRequest(
    private val offset: Int,
    limit: Int,
    sort: Sort = Sort.unsorted(),
) : PageRequest(offset / limit, limit, sort) {
    override fun getOffset(): Long = offset.toLong()
}
