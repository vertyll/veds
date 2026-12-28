package com.vertyll.veds.mail.infrastructure.web.dto

import org.springframework.http.HttpStatus

data class BatchItem(
    /** The address the message went to. */
    val id: String,
    /** The status a request for this one alone would have. */
    val status: Int,
    /** What went wrong, a key of the translation catalogue. */
    val description: String? = null,
) {
    companion object {
        fun sent(recipient: String): BatchItem = BatchItem(recipient, HttpStatus.NO_CONTENT.value())

        fun failed(recipient: String): BatchItem = BatchItem(recipient, HttpStatus.BAD_GATEWAY.value(), "mail.delivery.failed")
    }
}
