package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity

import com.vertyll.veds.projectmanagement.task.domain.model.TaskLinkType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "task_link",
    indexes = [Index(name = "idx_task_link_target_id", columnList = "target_id")],
)
internal class TaskLinkJpaEntity(
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    var id: UUID,
    @Column(name = "source_id", nullable = false, updatable = false)
    var sourceId: UUID,
    @Column(name = "target_id", nullable = false, updatable = false)
    var targetId: UUID,
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 16)
    var type: TaskLinkType,
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant,
)
