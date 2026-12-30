package com.vertyll.veds.translation.infrastructure.persistence.adapter

import com.vertyll.veds.shared.web.paging.Keyset
import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.sharedpaging.PageResult
import com.vertyll.veds.translation.domain.model.TranslationKey
import com.vertyll.veds.translation.domain.model.TranslationStatus
import com.vertyll.veds.translation.domain.repository.TranslationKeyRepository
import com.vertyll.veds.translation.infrastructure.persistence.entity.TranslationKeyJpaEntity
import com.vertyll.veds.translation.infrastructure.persistence.repository.TranslationKeyJpaRepository
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.TypedQuery
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

@Component
internal class TranslationKeyPersistenceAdapter(
    private val repository: TranslationKeyJpaRepository,
) : TranslationKeyRepository {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    override fun save(key: TranslationKey): TranslationKey = repository.save(key.toEntity()).toDomain()

    override fun saveAll(keys: Collection<TranslationKey>): List<TranslationKey> =
        repository.saveAll(keys.map { it.toEntity() }).map { it.toDomain() }

    override fun findByKey(key: String): TranslationKey? = repository.findByIdOrNull(key)?.toDomain()

    override fun search(
        searchTerm: String?,
        sourceService: String?,
        status: TranslationStatus?,
        pageRequest: PageRequest,
    ): PageResult<TranslationKey> {
        fun <T> TypedQuery<T>.applyCriteria(): TypedQuery<T> =
            setParameter("searchTerm", searchTerm)
                .setParameter("sourceService", sourceService)
                .setParameter("status", status?.name)

        val count = {
            entityManager
                .createQuery("SELECT COUNT(k) FROM TranslationKeyJpaEntity k WHERE $MATCHES", Long::class.javaObjectType)
                .applyCriteria()
                .singleResult
        }

        return PageResult
            .read(pageRequest, count, { key: TranslationKeyJpaEntity -> mapOf(KEY to key.key) }) { place, limit ->
                val query =
                    entityManager
                        .createQuery(
                            """
                            SELECT k FROM TranslationKeyJpaEntity k
                            WHERE $MATCHES AND ${BY_KEY.isBeyond(place)}
                            ORDER BY ${BY_KEY.orderFrom(place)}
                            """.trimIndent(),
                            TranslationKeyJpaEntity::class.java,
                        ).applyCriteria()
                BY_KEY.read(query, place, limit)
            }.map { it.toDomain() }
    }

    override fun findAll(): List<TranslationKey> = repository.findAll().map { it.toDomain() }

    private companion object {
        const val KEY = "key"
        const val MATCHES =
            """
            (:sourceService IS NULL OR k.sourceService = :sourceService)
            AND (
                :searchTerm IS NULL
                OR LOWER(k.key) LIKE LOWER(CONCAT('%', CAST(:searchTerm AS string), '%'))
                OR LOWER(COALESCE(k.description, '')) LIKE LOWER(CONCAT('%', CAST(:searchTerm AS string), '%'))
            )
            AND (
                :status IS NULL
                OR (:status = 'MISSING' AND EXISTS (
                    SELECT l FROM LanguageJpaEntity l
                    WHERE NOT EXISTS (
                        SELECT v FROM TranslationValueJpaEntity v
                        WHERE v.key = k.key AND v.language = l.tag AND COALESCE(v.overrideValue, v.defaultValue) IS NOT NULL
                    )
                ))
                OR (:status = 'OVERRIDDEN' AND EXISTS (
                    SELECT v FROM TranslationValueJpaEntity v WHERE v.key = k.key AND v.overrideValue IS NOT NULL
                ))
                OR (:status = 'OUTDATED' AND EXISTS (
                    SELECT v FROM TranslationValueJpaEntity v
                    WHERE v.key = k.key AND v.overrideValue IS NOT NULL AND v.overriddenDefault IS DISTINCT FROM v.defaultValue
                ))
            )
            """
        val BY_KEY = Keyset(Keyset.Field(name = KEY, expression = "k.key"))
    }
}

private fun TranslationKey.toEntity() =
    TranslationKeyJpaEntity(
        key = key,
        sourceService = sourceService,
        description = description,
        locked = locked,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

private fun TranslationKeyJpaEntity.toDomain() =
    TranslationKey(
        key = key,
        sourceService = sourceService,
        description = description,
        locked = locked,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
