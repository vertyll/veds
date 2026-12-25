package com.vertyll.veds.translation.domain.repository

import com.vertyll.veds.translation.domain.model.PageRequest
import com.vertyll.veds.translation.domain.model.PageResult
import com.vertyll.veds.translation.domain.model.TranslationKey
import com.vertyll.veds.translation.domain.model.TranslationStatus

interface TranslationKeyRepository {
    fun save(key: TranslationKey): TranslationKey

    fun saveAll(keys: Collection<TranslationKey>): List<TranslationKey>

    fun findByKey(key: String): TranslationKey?

    fun search(
        searchTerm: String?,
        sourceService: String?,
        status: TranslationStatus?,
        pageRequest: PageRequest,
    ): PageResult<TranslationKey>

    fun findAll(): List<TranslationKey>
}
