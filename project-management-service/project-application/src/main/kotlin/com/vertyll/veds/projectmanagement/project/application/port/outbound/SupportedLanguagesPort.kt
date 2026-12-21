package com.vertyll.veds.projectmanagement.project.application.port.outbound

import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag

fun interface SupportedLanguagesPort {
    fun supported(): Set<LanguageTag>
}
