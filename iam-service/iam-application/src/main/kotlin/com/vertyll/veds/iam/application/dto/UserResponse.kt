package com.vertyll.veds.iam.application.dto

data class UserResponse(
    val id: String,
    val keycloakId: String? = null,
    val firstName: String,
    val lastName: String,
    val email: String,
    val roles: Set<String>,
    val permissions: Set<String> = emptySet(),
    val avatar: ObjectReference? = null,
    val phoneNumber: String? = null,
    val address: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val version: Long? = null,
)
