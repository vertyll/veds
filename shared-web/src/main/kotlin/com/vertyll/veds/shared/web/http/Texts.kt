package com.vertyll.veds.shared.web.http

/** The text of an optional field without the spaces around it, or `null` where nothing is left of it. */
fun String?.trimmedOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
