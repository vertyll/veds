package com.vertyll.veds.projectmanagement.project.domain.model

/**
 * Which state of a role in iam-service a project role was built from. A role created anew under the
 * name of a removed one has a higher generation, and its versions start again.
 */
data class RoleRevision(
    val generation: Long,
    val version: Long,
) : Comparable<RoleRevision> {
    override fun compareTo(other: RoleRevision): Int = ORDER.compare(this, other)

    companion object {
        private val ORDER: Comparator<RoleRevision> = compareBy(RoleRevision::generation, RoleRevision::version)

        /** The revision of a role iam-service has not announced, older than any it has. */
        val NONE: RoleRevision = RoleRevision(generation = -1, version = -1)
    }
}
