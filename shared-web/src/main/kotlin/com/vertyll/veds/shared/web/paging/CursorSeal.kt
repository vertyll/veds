package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import jakarta.servlet.http.HttpServletRequest
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Turns a cursor into the text a client gets, and back.
 *
 * The text is encrypted, so a client cannot build on what is inside, and bound to the list it was given for: with
 * another path, filter or order it no longer opens.
 */
internal class CursorSeal(
    properties: PagingProperties,
) {
    private val key: SecretKey
    private val random = SecureRandom()

    init {
        val bytes = Base64.getDecoder().decode(properties.cursorKey)
        require(bytes.size == KEY_BYTES) { "application.paging.cursor-key is not $KEY_BYTES bytes" }
        key = SecretKeySpec(bytes, KEY_ALGORITHM)
    }

    fun seal(
        cursor: PageCursor,
        list: HttpServletRequest,
    ): String {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val sealed = cipher(Cipher.ENCRYPT_MODE, iv, list).doFinal(CursorKeys.write(cursor))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(iv + sealed)
    }

    /** @throws IllegalArgumentException when [text] is not a cursor of [list] */
    fun open(
        text: String,
        list: HttpServletRequest,
    ): PageCursor {
        val bytes = Base64.getUrlDecoder().decode(text)
        require(bytes.size > IV_BYTES) { "Not a cursor" }
        val opened =
            try {
                cipher(Cipher.DECRYPT_MODE, bytes.copyOf(IV_BYTES), list).doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES)
            } catch (exception: GeneralSecurityException) {
                throw IllegalArgumentException("Not a cursor of this list", exception)
            }
        return CursorKeys.read(opened)
    }

    private fun cipher(
        mode: Int,
        iv: ByteArray,
        list: HttpServletRequest,
    ): Cipher =
        Cipher.getInstance(CIPHER).apply {
            init(mode, key, GCMParameterSpec(TAG_BITS, iv))
            updateAAD(pathWithFiltersAndOrder(list).encodeToByteArray())
        }

    private fun pathWithFiltersAndOrder(list: HttpServletRequest): String =
        (list.parameterMap - PARAMETERS_OF_THE_PAGE)
            .toSortedMap()
            .entries
            .joinToString(separator = "&", prefix = "${list.requestURI}?") { (name, values) -> "$name=${values.contentToString()}" }

    companion object {
        const val CURSOR = "cursor"

        private const val KEY_ALGORITHM = "AES"
        private const val KEY_BYTES = 32
        private const val CIPHER = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128

        private val PARAMETERS_OF_THE_PAGE = setOf(CURSOR, "limit")
    }
}
