package com.vertyll.veds.projectmanagement.project.infrastructure.kafka

internal object ProjectKafkaTopics {
    const val PROJECT_MEMBER_INVITED = "project-member-invited"
    const val PROJECT_MEMBER_JOINED = "project-member-joined"

    object Consumed {
        const val ROLE_PERMISSIONS_CHANGED = "role-permissions-changed"
    }
}
