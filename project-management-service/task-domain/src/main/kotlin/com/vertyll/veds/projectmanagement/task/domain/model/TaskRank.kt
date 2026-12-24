package com.vertyll.veds.projectmanagement.task.domain.model

/**
 * A task's place in its project's order. Ranks leave room between neighbors, so moving one task
 * changes that task alone; only when the room between two runs out are the ranks spread again.
 */
object TaskRank {
    const val STEP: Long = 65_536

    fun after(last: Long?): Long = (last ?: 0) + STEP

    /** Null when no rank is left between the two. */
    fun between(
        lower: Long?,
        upper: Long,
    ): Long? {
        lower ?: return upper - STEP
        val middle = lower + (upper - lower) / 2
        return middle.takeIf { it > lower && it < upper }
    }
}
