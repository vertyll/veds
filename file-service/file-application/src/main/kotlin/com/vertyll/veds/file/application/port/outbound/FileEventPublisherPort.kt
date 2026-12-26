package com.vertyll.veds.file.application.port.outbound

import com.vertyll.veds.file.domain.model.StoredFile

@Suppress("kotlin:S6517")
interface FileEventPublisherPort {
    fun publishFileDeleted(file: StoredFile)
}
