package com.vertyll.veds.file.application.dto

import com.vertyll.veds.file.domain.model.FileScope
import java.util.UUID

/** What a file belongs to: the [type] of that object, and its [id] once the file is attached to it. */
data class FileScopeResponse(
    val type: FileScope,
    val id: UUID?,
)
