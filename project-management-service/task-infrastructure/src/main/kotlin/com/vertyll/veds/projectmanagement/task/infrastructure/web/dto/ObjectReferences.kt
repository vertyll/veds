package com.vertyll.veds.projectmanagement.task.infrastructure.web.dto

import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import java.util.UUID

internal fun Set<ObjectReference>.ids(): Set<UUID> = mapTo(mutableSetOf()) { it.id }
