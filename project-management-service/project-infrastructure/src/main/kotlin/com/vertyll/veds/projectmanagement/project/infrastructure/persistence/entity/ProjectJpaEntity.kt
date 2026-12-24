package com.vertyll.veds.projectmanagement.project.infrastructure.persistence.entity

import com.vertyll.veds.projectmanagement.project.domain.model.EstimationUnit
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "project",
    indexes = [
        Index(name = "idx_project_owner_id", columnList = "owner_id"),
        Index(name = "idx_project_type_id", columnList = "type_id"),
        Index(name = "idx_project_is_active", columnList = "is_active"),
    ],
)
internal class ProjectJpaEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: UUID,
    @Column(name = "name", nullable = false)
    var name: String,
    @Column(name = "description", columnDefinition = "TEXT")
    var description: String? = null,
    @Column(name = "icon_file_id")
    var iconFileId: UUID? = null,
    @Column(name = "type_id")
    var typeId: UUID? = null,
    @Column(name = "owner_id", nullable = false)
    var ownerId: UUID,
    @Column(name = "hidden_work_log_enabled", nullable = false)
    var hiddenWorkLogEnabled: Boolean = false,
    @Column(name = "work_log_description_required", nullable = false)
    var workLogDescriptionRequired: Boolean = false,
    @Enumerated(EnumType.STRING)
    @Column(name = "estimation_unit", nullable = false)
    var estimationUnit: EstimationUnit = EstimationUnit.STORY_POINTS,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true,
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
    @Version
    @Column(name = "version")
    var version: Long? = null,
)
