package com.vertyll.veds.shared.translation.client

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * Registers the service's declared keys with `translation-service` at start-up.
 *
 * A service opts in by exposing a [TranslationCatalog] bean.
 *
 * Registration happens off the start-up thread and keeps retrying, so a service
 * that boots before translation-service does not depend on the order the two came
 * up in. A key that never registered renders as the key itself to every reader,
 * which is why one failed attempt is not the end of it.
 *
 * Failure never stops the service. Refusing to boot would let a brief outage of
 * translation-service take down every other service with it.
 */
@Component
class TranslationCatalogRegistrationRunner(
    private val catalogs: List<TranslationCatalog>,
    private val registrar: TranslationCatalogRegistrarAdapter,
    private val properties: TranslationClientProperties,
) : ApplicationRunner {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (catalogs.isEmpty()) {
            logger.debug("No translation catalog declared, nothing to register")
            return
        }

        val worker =
            Executors.newSingleThreadScheduledExecutor { runnable ->
                Thread(runnable, "translation-registration")
            }
        worker.execute { registerUntilAccepted(worker) }
    }

    private fun registerUntilAccepted(worker: ScheduledExecutorService) {
        val pending = catalogs.filterNot(::register)

        if (pending.isEmpty()) {
            worker.shutdown()
            return
        }

        logger.warn(
            "{} catalog(s) not registered yet; retrying in {}s",
            pending.size,
            properties.registrationRetryInterval.seconds,
        )
        worker.schedule(
            { registerUntilAccepted(worker) },
            properties.registrationRetryInterval.seconds,
            TimeUnit.SECONDS,
        )
    }

    private fun register(catalog: TranslationCatalog): Boolean =
        try {
            registrar.register(catalog)
            logger.info(
                "Registered {} translation keys from {}",
                catalog.definitions.size,
                catalog.sourceService,
            )
            true
        } catch (e: Exception) {
            logger.error(
                "Could not register the translation catalog for {}: {}",
                catalog.sourceService,
                e.message,
            )
            false
        }
}
