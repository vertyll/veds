package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Embeddable

@Embeddable
internal class SprintOutcomeEmbeddable(
    @Column(name = "total_tasks")
    var totalTasks: Int,
    @Column(name = "completed_tasks")
    var completedTasks: Int,
    @Column(name = "total_points")
    var totalPoints: Int,
    @Column(name = "completed_points")
    var completedPoints: Int,
)
