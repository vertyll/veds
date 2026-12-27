package com.vertyll.veds.projectmanagement.project.application.dto

import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortOrder
import com.vertyll.veds.sharedpaging.PageRequest
import java.util.UUID

data class ProjectSearchParams(
    val page: PageRequest,
    val searchTerm: String? = null,
    val typeId: UUID? = null,
    val onlyActive: Boolean = true,
    val ownedOnly: Boolean = false,
    /** The first decides; the rest order what it leaves equal. */
    val sort: List<ProjectSortOrder> = emptyList(),
)
