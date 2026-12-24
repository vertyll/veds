package com.vertyll.veds.projectmanagement.task.application.port.outbound

import com.vertyll.veds.projectmanagement.task.application.dto.OpenTask
import com.vertyll.veds.projectmanagement.task.application.dto.TaskCommentResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskLinkView
import com.vertyll.veds.projectmanagement.task.application.dto.TaskListItemResponse
import com.vertyll.veds.projectmanagement.task.application.dto.TaskReferenceView
import com.vertyll.veds.projectmanagement.task.application.dto.WorkLogPageResponse
import com.vertyll.veds.projectmanagement.task.domain.model.LanguageTag
import com.vertyll.veds.projectmanagement.task.domain.model.PageRequest
import com.vertyll.veds.projectmanagement.task.domain.model.PageResult
import com.vertyll.veds.projectmanagement.task.domain.model.TaskReader
import com.vertyll.veds.projectmanagement.task.domain.model.TaskSearchCriteria
import com.vertyll.veds.projectmanagement.task.domain.model.WorkLogVisibility
import java.util.UUID

interface TaskQueryPort {
    fun searchTasks(
        criteria: TaskSearchCriteria,
        pageRequest: PageRequest,
        language: LanguageTag,
    ): PageResult<TaskListItemResponse>

    /** The tasks of these ids the reader may see. */
    fun findReferences(
        taskIds: Collection<UUID>,
        reader: TaskReader,
    ): List<TaskReferenceView>

    /** Links to the tasks the reader may see. */
    fun findLinks(
        taskId: UUID,
        reader: TaskReader,
    ): List<TaskLinkView>

    /** The projects in which a user is assigned an unfinished task. */
    fun findProjectsWithOpenTasksOf(userId: UUID): Set<UUID>

    /** The unfinished tasks assigned to a user in the given projects, the ones due first ahead. */
    fun findOpenTasksOf(
        userId: UUID,
        projectIds: Set<UUID>,
        pageRequest: PageRequest,
    ): PageResult<OpenTask>

    /** The comments the reader may see. */
    fun findComments(
        taskId: UUID,
        reader: TaskReader,
    ): List<TaskCommentResponse>

    fun findWorkLog(
        taskId: UUID,
        readerId: UUID,
        readsHidden: Boolean,
        visibility: WorkLogVisibility,
        pageRequest: PageRequest,
    ): WorkLogPageResponse
}
