package com.vertyll.veds.projectmanagement.project.domain.service

internal fun interface AccessRule {
    fun evaluate(request: AccessRequest): AccessDecision?
}
