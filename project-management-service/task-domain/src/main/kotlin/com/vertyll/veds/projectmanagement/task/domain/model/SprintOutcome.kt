package com.vertyll.veds.projectmanagement.task.domain.model

/** What a sprint held and what of it was finished, fixed when it ended: its unfinished tasks move on. */
data class SprintOutcome(
    val totalTasks: Int,
    val completedTasks: Int,
    val totalPoints: Int,
    val completedPoints: Int,
) {
    companion object {
        fun of(tasks: Collection<Task>): SprintOutcome {
            val completed = tasks.filter { it.isCompleted }
            return SprintOutcome(
                totalTasks = tasks.size,
                completedTasks = completed.size,
                totalPoints = tasks.sumOf { it.plan.storyPoints ?: 0 },
                completedPoints = completed.sumOf { it.plan.storyPoints ?: 0 },
            )
        }
    }
}
