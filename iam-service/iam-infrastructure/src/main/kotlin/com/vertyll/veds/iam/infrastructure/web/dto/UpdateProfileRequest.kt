package com.vertyll.veds.iam.infrastructure.web.dto

import com.vertyll.veds.iam.application.command.UpdateProfileCommand
import com.vertyll.veds.iam.application.dto.ObjectReference
import com.vertyll.veds.shared.web.http.trimmedOrNull
import jakarta.validation.constraints.NotBlank

data class UpdateProfileRequest(
    @field:NotBlank(message = "validation.iam.firstNameRequired")
    val firstName: String,
    @field:NotBlank(message = "validation.iam.lastNameRequired")
    val lastName: String,
    val avatar: ObjectReference? = null,
    val phoneNumber: String? = null,
    val address: String? = null,
) {
    fun toCommand(): UpdateProfileCommand =
        UpdateProfileCommand(
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            avatarFileId = avatar?.id,
            phoneNumber = phoneNumber.trimmedOrNull(),
            address = address.trimmedOrNull(),
        )
}
