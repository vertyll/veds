package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortOrder
import java.util.UUID

data class ProjectSearchParams(
    val searchTerm: String? = null,
    val typeId: UUID? = null,
    val onlyActive: Boolean = true,
    val ownedOnly: Boolean = false,
    /** The first decides; the rest order what it leaves equal. */
    val sort: List<ProjectSortOrder> = emptyList(),
    val offset: Int = 0,
    val limit: Int = DEFAULT_LIMIT,
) {
    companion object {
        const val DEFAULT_LIMIT = 20
    }
}
