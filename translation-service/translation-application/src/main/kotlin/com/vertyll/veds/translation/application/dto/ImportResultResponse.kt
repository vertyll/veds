package com.vertyll.veds.translation.application.dto

/** How many texts of a spreadsheet differed from the catalogue, counted by key, and how many did not. */
data class ImportResultResponse(
    val updated: Int,
    val unchanged: Int,
)
