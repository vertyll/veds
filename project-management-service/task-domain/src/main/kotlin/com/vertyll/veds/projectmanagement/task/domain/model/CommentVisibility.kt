package com.vertyll.veds.projectmanagement.task.domain.model

/** Who reads a comment: everybody in the project, or only its author and those who may read the team's comments. */
enum class CommentVisibility {
    PROJECT,
    TEAM,
}
