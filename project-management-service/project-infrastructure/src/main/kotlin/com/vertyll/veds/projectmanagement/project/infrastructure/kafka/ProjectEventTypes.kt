package com.vertyll.veds.projectmanagement.project.infrastructure.kafka

/** The CloudEvents types of the messages the project module publishes. */
internal object ProjectEventTypes {
    const val PROJECT_MEMBER_INVITED = "com.vertyll.veds.project_member.invited"
    const val PROJECT_MEMBER_JOINED = "com.vertyll.veds.project_member.joined"
}
