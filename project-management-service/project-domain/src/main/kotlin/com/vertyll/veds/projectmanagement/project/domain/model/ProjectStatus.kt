@file:OptIn(ExperimentalUuidApi::class)

package com.vertyll.veds.projectmanagement.project.domain.model

import java.time.Instant
import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid

data class ProjectStatus(
    val id: UUID = Uuid.generateV7().toJavaUuid(),
    val projectId: UUID,
    val color: String,
    val stage: StatusStage,
    val position: Int,
    val isActive: Boolean = true,
    val translations: Set<Translation> = emptySet(),
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val version: Long? = null,
) {
    init {
        require(color.isNotBlank()) { "status color must not be blank" }
        require(position >= 0) { "status position must not be negative" }
        requireAtLeastOneTranslation(translations)
    }

    fun translationFor(language: LanguageTag): Translation = translations.resolveFor(language)

    fun recolor(newColor: String): ProjectStatus = copy(color = newColor, updatedAt = Instant.now())

    fun moveToStage(newStage: StatusStage): ProjectStatus =
        if (stage == newStage) this else copy(stage = newStage, updatedAt = Instant.now())

    fun placeAt(newPosition: Int): ProjectStatus =
        if (position == newPosition) this else copy(position = newPosition, updatedAt = Instant.now())

    fun retranslate(newTranslations: Set<Translation>): ProjectStatus = copy(translations = newTranslations, updatedAt = Instant.now())

    fun deactivate(): ProjectStatus = copy(isActive = false, updatedAt = Instant.now())

    fun activate(): ProjectStatus = copy(isActive = true, updatedAt = Instant.now())

    companion object {
        fun create(
            projectId: UUID,
            color: String,
            stage: StatusStage,
            position: Int,
            translations: Set<Translation>,
        ): ProjectStatus =
            ProjectStatus(
                projectId = projectId,
                color = color,
                stage = stage,
                position = position,
                translations = translations,
            )
    }
}
