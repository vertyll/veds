package com.vertyll.veds.iam.application.port.inbound.query

import com.vertyll.veds.iam.application.dto.PagedResponse
import com.vertyll.veds.iam.application.dto.UserResponse
import com.vertyll.veds.iam.domain.model.PageRequest
import java.util.UUID

interface UserQueryUseCase {
    fun getAllUsers(pageRequest: PageRequest): PagedResponse<UserResponse>

    fun searchUsers(
        term: String,
        pageRequest: PageRequest,
    ): PagedResponse<UserResponse>

    fun getUserById(id: Long): UserResponse

    fun getUserByEmail(email: String): UserResponse

    fun getUserByKeycloakId(keycloakId: UUID): UserResponse
}
