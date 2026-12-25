package com.vertyll.veds.file.infrastructure.web.dto

import com.vertyll.veds.file.application.dto.ObjectReference

data class AttachFileRequest(
    val scope: ObjectReference,
)
