package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.project.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectCategoryResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectListItemResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectMemberResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectMemberRoleResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectMemberUserResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectResponse
import com.vertyll.veds.projectmanagement.project.application.dto.ProjectStatusResponse
import com.vertyll.veds.projectmanagement.project.application.port.outbound.ProjectQueryPort
import com.vertyll.veds.projectmanagement.project.domain.model.EstimationUnit
import com.vertyll.veds.projectmanagement.project.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSearchCriteria
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortField
import com.vertyll.veds.projectmanagement.project.domain.model.ProjectSortOrder
import com.vertyll.veds.projectmanagement.project.domain.model.StatusStage
import com.vertyll.veds.projectmanagement.project.domain.model.Translation
import com.vertyll.veds.projectmanagement.project.domain.model.resolveFor
import com.vertyll.veds.shared.web.paging.Keyset
import com.vertyll.veds.sharedpaging.PageRequest
import com.vertyll.veds.sharedpaging.PageResult
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import jakarta.persistence.TypedQuery
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

private const val PROJECT_ID_PARAM = "projectId"

@Component
internal class ProjectQueryAdapter : ProjectQueryPort {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    override fun findProject(projectId: UUID): ProjectResponse? {
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT p.id, p.name, p.description, p.isActive,
                           p.typeId, p.iconFileId, p.ownerId, p.createdAt, p.updatedAt, p.version,
                           p.hiddenWorkLogEnabled, p.estimationUnit, p.workLogDescriptionRequired
                    FROM ProjectJpaEntity p
                    WHERE p.id = :projectId
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).setParameter(PROJECT_ID_PARAM, projectId)
                .resultList

        return rows.firstOrNull()?.let { r ->
            ProjectResponse(
                id = r[0] as UUID,
                name = r[1] as String,
                description = r[2] as String?,
                isActive = r[3] as Boolean,
                type = ObjectReference.ofNullable(r[PROJECT_TYPE_ID] as UUID?),
                icon = ObjectReference.ofNullable(r[PROJECT_ICON_FILE_ID] as UUID?),
                owner = ObjectReference(r[PROJECT_OWNER_ID] as UUID),
                createdAt = r[7] as Instant,
                updatedAt = r[8] as Instant,
                version = r[9] as Long?,
                hiddenWorkLogEnabled = r[10] as Boolean,
                estimationUnit = r[11] as EstimationUnit,
                workLogDescriptionRequired = r[12] as Boolean,
            )
        }
    }

    override fun searchProjects(
        criteria: ProjectSearchCriteria,
        pageRequest: PageRequest,
    ): PageResult<ProjectListItemResponse> {
        val where =
            """
            WHERE (
                p.ownerId = :requesterId
                OR (:ownedOnly = FALSE AND EXISTS (
                    SELECT 1 FROM ProjectMemberJpaEntity m
                    WHERE m.projectId = p.id AND m.userId = :requesterId
                ))
            )
            AND (:onlyActive = FALSE OR p.isActive = TRUE)
            AND (:typeId IS NULL OR p.typeId = :typeId)
            AND (
                :searchTerm IS NULL
                OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:searchTerm AS string), '%'))
                OR LOWER(COALESCE(p.description, '')) LIKE LOWER(CONCAT('%', CAST(:searchTerm AS string), '%'))
            )
            """.trimIndent()

        val order = Keyset(criteria.sort.ifEmpty { NEWEST_FIRST }.map { it.toField() } + Keyset.Field(name = "id", expression = "p.id"))
        val count = {
            entityManager
                .createQuery("SELECT COUNT(p) FROM ProjectJpaEntity p $where", Long::class.javaObjectType)
                .applyCriteria(criteria)
                .singleResult
        }

        return PageResult
            .read(pageRequest, count, order::keysOf) { place, limit ->
                val query =
                    entityManager
                        .createQuery(
                            """
                            SELECT p.id, p.name, p.description, p.isActive,
                                   p.iconFileId, p.typeId, p.createdAt, p.version,
                                   (SELECT COUNT(m) FROM ProjectMemberJpaEntity m WHERE m.projectId = p.id),
                                   ${order.columns}
                            FROM ProjectJpaEntity p
                            $where AND ${order.isBeyond(place)}
                            ORDER BY ${order.orderFrom(place)}
                            """.trimIndent(),
                            Array<Any>::class.java,
                        ).applyCriteria(criteria)
                order.read(query, place, limit)
            }.map { r ->
                ProjectListItemResponse(
                    id = r[0] as UUID,
                    name = r[1] as String,
                    description = r[2] as String?,
                    isActive = r[3] as Boolean,
                    icon = ObjectReference.ofNullable(r[LISTED_ICON_FILE_ID] as UUID?),
                    type = ObjectReference.ofNullable(r[LISTED_TYPE_ID] as UUID?),
                    memberCount = (r[8] as Long).toInt(),
                    createdAt = r[6] as Instant,
                    version = r[7] as Long?,
                )
            }
    }

    override fun findMembers(
        projectId: UUID,
        language: LanguageTag,
    ): List<ProjectMemberResponse> {
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT m.id, m.projectId, m.userId, u.email, u.firstName, u.lastName, u.avatarFileId,
                           m.roleId, r.code, m.assignedAt, m.version
                    FROM ProjectMemberJpaEntity m
                    JOIN UserRefJpaEntity u ON u.userId = m.userId
                    JOIN ProjectRoleJpaEntity r ON r.id = m.roleId
                    WHERE m.projectId = :projectId
                    ORDER BY m.assignedAt
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).setParameter(PROJECT_ID_PARAM, projectId)
                .resultList

        val roleTranslations = allTranslationsOf(table = "project_role_translation", ownerColumn = "project_role_id")
        val rolePermissions = permissionsByRole(rows.mapTo(mutableSetOf()) { it[MEMBER_ROLE_ID] as UUID })

        return rows.map { r ->
            val roleId = r[MEMBER_ROLE_ID] as UUID
            val roleName = roleTranslations.getValue(roleId).resolveFor(language)
            ProjectMemberResponse(
                id = r[MEMBER_ID] as UUID,
                project = ObjectReference(r[MEMBER_PROJECT_ID] as UUID),
                user =
                    ProjectMemberUserResponse(
                        id = r[MEMBER_USER_ID] as UUID,
                        email = r[MEMBER_EMAIL] as String,
                        displayName =
                            listOfNotNull(r[MEMBER_FIRST_NAME] as String?, r[MEMBER_LAST_NAME] as String?)
                                .joinToString(" ")
                                .ifBlank { r[MEMBER_EMAIL] as String },
                        avatar = ObjectReference.ofNullable(r[MEMBER_AVATAR_FILE_ID] as UUID?),
                    ),
                role =
                    ProjectMemberRoleResponse(
                        id = roleId,
                        code = r[MEMBER_ROLE_CODE] as String,
                        name = roleName.name,
                        language = roleName.language.value,
                        permissions = rolePermissions[roleId].orEmpty(),
                    ),
                assignedAt = r[MEMBER_ASSIGNED_AT] as Instant,
                version = r[MEMBER_VERSION] as Long?,
            )
        }
    }

    private fun permissionsByRole(roleIds: Set<UUID>): Map<UUID, Set<String>> {
        if (roleIds.isEmpty()) return emptyMap()

        return entityManager
            .createNativeQuery(
                "SELECT project_role_id, permission FROM project_role_permission WHERE project_role_id IN (:roleIds)",
            ).setParameter("roleIds", roleIds)
            .resultList
            .map { it as Array<*> }
            .groupBy({ it[0] as UUID }, { it[1] as String })
            .mapValues { (_, permissions) -> permissions.toSet() }
    }

    override fun findCategories(
        projectId: UUID,
        language: LanguageTag,
    ): List<ProjectCategoryResponse> {
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT c.id, c.projectId, c.color, c.isActive, c.version
                    FROM ProjectCategoryJpaEntity c
                    WHERE c.projectId = :projectId
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).setParameter(PROJECT_ID_PARAM, projectId)
                .resultList

        val all = allTranslationsOf(table = "project_category_translation", ownerColumn = "project_category_id")

        return rows.map { r ->
            val id = r[0] as UUID
            val resolved = all[id].orEmpty().resolveFor(language)
            ProjectCategoryResponse(
                id = id,
                project = ObjectReference(r[1] as UUID),
                name = resolved.name,
                language = resolved.language.value,
                color = r[2] as String,
                isActive = r[3] as Boolean,
                version = r[4] as Long?,
            )
        }
    }

    override fun findStatuses(
        projectId: UUID,
        language: LanguageTag,
    ): List<ProjectStatusResponse> {
        val rows =
            entityManager
                .createQuery(
                    """
                    SELECT s.id, s.projectId, s.color, s.isActive, s.version, s.stage, s.position
                    FROM ProjectStatusJpaEntity s
                    WHERE s.projectId = :projectId
                    ORDER BY s.position
                    """.trimIndent(),
                    Array<Any>::class.java,
                ).setParameter(PROJECT_ID_PARAM, projectId)
                .resultList

        val all = allTranslationsOf(table = "project_status_translation", ownerColumn = "project_status_id")

        return rows.map { r ->
            val id = r[0] as UUID
            val resolved = all[id].orEmpty().resolveFor(language)
            ProjectStatusResponse(
                id = id,
                project = ObjectReference(r[1] as UUID),
                name = resolved.name,
                language = resolved.language.value,
                color = r[2] as String,
                stage = r[5] as StatusStage,
                position = r[6] as Int,
                isActive = r[3] as Boolean,
                version = r[4] as Long?,
            )
        }
    }

    private fun allTranslationsOf(
        table: String,
        ownerColumn: String,
    ): Map<UUID, Set<Translation>> {
        val rows =
            entityManager
                .createNativeQuery("SELECT $ownerColumn, language, name, description FROM $table")
                .resultList
                .map { it as Array<*> }

        return rows
            .groupBy { it[0] as UUID }
            .mapValues { (_, group) ->
                group
                    .map { entry ->
                        Translation(
                            language = LanguageTag.of(entry[1] as String),
                            name = entry[2] as String,
                            description = entry[3] as String?,
                        )
                    }.toSet()
            }
    }

    private fun <T> TypedQuery<T>.applyCriteria(criteria: ProjectSearchCriteria) =
        setParameter("requesterId", criteria.requesterId)
            .setParameter("ownedOnly", criteria.ownedOnly)
            .setParameter("onlyActive", criteria.onlyActive)
            .setParameter("typeId", criteria.typeId)
            .setParameter("searchTerm", criteria.searchTerm)

    private fun ProjectSortOrder.toField(): Keyset.Field =
        when (field) {
            ProjectSortField.NAME -> Keyset.Field(name = "name", expression = "p.name", descending = descending)
            ProjectSortField.CREATED_AT -> Keyset.Field(name = "createdAt", expression = "p.createdAt", descending = descending)
            ProjectSortField.UPDATED_AT -> Keyset.Field(name = "updatedAt", expression = "p.updatedAt", descending = descending)
        }

    private companion object {
        private val NEWEST_FIRST = listOf(ProjectSortOrder(ProjectSortField.CREATED_AT, descending = true))
        private const val PROJECT_TYPE_ID = 4
        private const val PROJECT_ICON_FILE_ID = 5
        private const val PROJECT_OWNER_ID = 6

        private const val LISTED_ICON_FILE_ID = 4
        private const val LISTED_TYPE_ID = 5

        private const val MEMBER_ID = 0
        private const val MEMBER_PROJECT_ID = 1
        private const val MEMBER_USER_ID = 2
        private const val MEMBER_EMAIL = 3
        private const val MEMBER_FIRST_NAME = 4
        private const val MEMBER_LAST_NAME = 5
        private const val MEMBER_AVATAR_FILE_ID = 6
        private const val MEMBER_ROLE_ID = 7
        private const val MEMBER_ROLE_CODE = 8
        private const val MEMBER_ASSIGNED_AT = 9
        private const val MEMBER_VERSION = 10
    }
}
