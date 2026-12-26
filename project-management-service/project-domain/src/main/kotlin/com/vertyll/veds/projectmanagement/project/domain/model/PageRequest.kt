package com.vertyll.veds.projectmanagement.project.domain.model

/** Which part of a list to read: how many entries to skip, and how many to give. */
data class PageRequest(
    val offset: Int,
    val limit: Int,
) {
    init {
        require(offset >= 0) { "offset must be >= 0" }
        require(limit > 0) { "limit must be > 0" }
    }
}
