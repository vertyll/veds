package com.vertyll.veds.shared.web.paging

import org.springframework.boot.context.properties.ConfigurationProperties

/** What the links between the pages of a list are made with. */
@ConfigurationProperties("application.paging")
data class PagingProperties(
    /** The AES key that seals the cursors, 32 random bytes in Base64. */
    val cursorKey: String,
    /** Where clients reach the API, which the links begin with. */
    val publicUrl: String,
) {
    /** Without the key, so that it reaches no log. */
    override fun toString(): String = "PagingProperties(publicUrl=$publicUrl)"
}
