package com.vertyll.veds.template.infrastructure.kafka

/** The CloudEvents types of the messages this service publishes. */
internal object TemplateEventTypes {
    const val TEMPLATE_PROCESSED = "com.vertyll.veds.template.processed"
    const val TEMPLATE_FAILED = "com.vertyll.veds.template.failed"
}
