package com.vertyll.veds.projectmanagement.task.infrastructure.persistence.query

import com.vertyll.veds.projectmanagement.task.application.dto.ObjectReference
import com.vertyll.veds.projectmanagement.task.application.dto.TaskUserView
import com.vertyll.veds.projectmanagement.task.domain.repository.UserDirectoryRepository
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.springframework.stereotype.Component
import java.util.UUID

/** Names the people tasks refer to by id. */
@Component
internal class TaskPeopleReader(
    private val userDirectory: UserDirectoryRepository,
) {
    @PersistenceContext
    private lateinit var entityManager: EntityManager

    fun assigneesFor(taskIds: List<UUID>): Map<UUID, List<TaskUserView>> {
        if (taskIds.isEmpty()) return emptyMap()

        val links =
            entityManager
                .createNativeQuery("SELECT task_id, user_id FROM task_assignee WHERE task_id IN (:ids)")
                .setParameter("ids", taskIds)
                .resultList
                .map { it as Array<*> }

        val people = peopleOf(links.map { it[1] as UUID })

        return links
            .groupBy { it[0] as UUID }
            .mapValues { (_, rows) -> rows.map { people.getValue(it[1] as UUID) } }
    }

    fun peopleOf(userIds: Collection<UUID>): Map<UUID, TaskUserView> {
        val distinctIds = userIds.toSet()
        if (distinctIds.isEmpty()) return emptyMap()

        val known = userDirectory.findAllByIds(distinctIds).associateBy { it.userId }
        // Someone the directory does not know yet is shown by id: their account's event may still be on its way.
        return distinctIds.associateWith { userId ->
            TaskUserView(
                id = userId,
                displayName = known[userId]?.displayName ?: userId.toString(),
                avatar = ObjectReference.ofNullable(known[userId]?.avatarFileId),
            )
        }
    }
}
