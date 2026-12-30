package com.vertyll.veds.translation.application.command

data class RegisterCatalogCommand(
    val sourceService: String,
    val entries: List<CatalogEntryCommand>,
)
