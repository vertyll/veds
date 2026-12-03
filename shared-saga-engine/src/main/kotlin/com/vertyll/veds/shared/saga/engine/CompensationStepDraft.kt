package com.vertyll.veds.shared.saga.engine

import com.vertyll.veds.shared.saga.SagaStepStatus
import java.time.Instant

/** What a compensation step records, before a service gives it its own persistent form. */
data class CompensationStepDraft(
    /** The saga the step belongs to. */
    val sagaId: String,
    /** The name of the compensation step. */
    val stepName: String,
    /** The status the step is recorded with. */
    val status: SagaStepStatus,
    /** When the step was created. */
    val createdAt: Instant,
    /** When the compensation finished. */
    val completedAt: Instant,
    /** The id of the step this one compensates. */
    val compensationStepId: Long,
)
