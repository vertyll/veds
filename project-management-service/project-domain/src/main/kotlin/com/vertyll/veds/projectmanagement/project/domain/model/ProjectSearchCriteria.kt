package com.vertyll.veds.projectmanagement.project.domain.model

import java.util.UUID

data class ProjectSearchCriteria(
    val requesterId: UUID,
    val searchTerm: String? = null,
    val typeId: UUID? = null,
    val onlyActive: Boolean = true,
    val ownedOnly: Boolean = false,
    /** The first decides; the rest order what it leaves equal. */
    val sort: List<ProjectSortOrder> = emptyList(),
)
