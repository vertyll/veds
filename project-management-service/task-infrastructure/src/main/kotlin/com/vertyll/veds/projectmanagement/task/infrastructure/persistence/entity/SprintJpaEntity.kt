package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity

import com.vertyll.veds.projectmanagement.task.domain.model.SprintState
import jakarta.persistence.Column
import jakarta.persistence.Embedded
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(
    name = "sprint",
    indexes = [Index(name = "idx_sprint_project_id_created_at", columnList = "project_id, created_at")],
)
internal class SprintJpaEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: UUID,
    @Column(name = "project_id", nullable = false, updatable = false)
    var projectId: UUID,
    @Column(name = "name", nullable = false)
    var name: String,
    @Column(name = "goal", columnDefinition = "TEXT")
    var goal: String?,
    @Column(name = "starts_on")
    var startDate: LocalDate?,
    @Column(name = "ends_on")
    var endDate: LocalDate?,
    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 16)
    var state: SprintState,
    @Column(name = "committed_points")
    var committedPoints: Int?,
    @Embedded
    var outcome: SprintOutcomeEmbeddable?,
    @Column(name = "completed_at")
    var completedAt: Instant?,
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant,
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant,
    @Version
    @Column(name = "version", nullable = false)
    var version: Long?,
)
