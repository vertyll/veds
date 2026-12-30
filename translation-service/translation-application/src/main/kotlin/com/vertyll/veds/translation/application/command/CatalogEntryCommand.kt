package com.vertyll.veds.translation.application.command

data class CatalogEntryCommand(
    val key: String,
    val description: String?,
    val defaultValues: Map<String, String>,
    val locked: Boolean = false,
)
