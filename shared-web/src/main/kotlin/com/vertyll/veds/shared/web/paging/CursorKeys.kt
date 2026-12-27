package com.vertyll.veds.shared.web.paging

import com.vertyll.veds.sharedpaging.PageCursor
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Writes a cursor as bytes, each value with its type, and reads it back. */
internal object CursorKeys {
    private const val TEXT = 'T'
    private const val INTEGER = 'I'
    private const val LONG = 'L'
    private const val INSTANT = 'M'
    private const val DATE = 'D'
    private const val IDENTIFIER = 'U'

    fun write(cursor: PageCursor): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeBoolean(cursor.backward)
            out.writeByte(cursor.keys.size)
            for ((name, value) in cursor.keys) {
                out.writeUTF(name)
                out.writeChar(typeOf(value).code)
                out.writeUTF(value.toString())
            }
        }
        return bytes.toByteArray()
    }

    fun read(bytes: ByteArray): PageCursor =
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val backward = input.readBoolean()
            val keys = List(input.readByte().toInt()) { input.readUTF() to parse(input.readChar(), input.readUTF()) }
            PageCursor(keys.toMap(), backward)
        }

    private fun typeOf(value: Any): Char =
        when (value) {
            is String -> TEXT
            is Int -> INTEGER
            is Long -> LONG
            is Instant -> INSTANT
            is LocalDate -> DATE
            is UUID -> IDENTIFIER
            else -> throw IllegalArgumentException("A list cannot be sorted by ${value.javaClass}")
        }

    private fun parse(
        type: Char,
        text: String,
    ): Any =
        when (type) {
            TEXT -> text
            INTEGER -> text.toInt()
            LONG -> text.toLong()
            INSTANT -> Instant.parse(text)
            DATE -> LocalDate.parse(text)
            IDENTIFIER -> UUID.fromString(text)
            else -> throw IllegalArgumentException("Not a type of a value: $type")
        }
}
