package com.vertyll.veds.file.infrastructure.web.dto

import com.vertyll.veds.file.domain.model.FileScope
import java.util.UUID

/** What a file is for: the [type] of the object it belongs to, and that object's [id] where it exists already. */
data class FileScopeRequest(
    val type: FileScope = FileScope.TASK_ATTACHMENT,
    val id: UUID? = null,
)
