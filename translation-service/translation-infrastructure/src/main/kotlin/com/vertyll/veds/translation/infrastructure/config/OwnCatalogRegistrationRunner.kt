package com.vertyll.veds.translation.infrastructure.config

import com.vertyll.veds.sharedtranslation.TranslationCatalog
import com.vertyll.veds.translation.application.command.CatalogEntryCommand
import com.vertyll.veds.translation.application.command.RegisterCatalogCommand
import com.vertyll.veds.translation.application.port.inbound.command.TranslationCommandUseCase
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component

@Component
@Order(2)
internal class OwnCatalogRegistrationRunner(
    private val catalogs: List<TranslationCatalog>,
    private val commands: TranslationCommandUseCase,
) : ApplicationRunner {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        catalogs.forEach { catalog ->
            try {
                val applied = commands.registerCatalog(catalog.toCommand())
                logger.info("Registered {} own translation keys from {}", applied, catalog.sourceService)
            } catch (e: Exception) {
                logger.error(
                    "Could not register the own translation catalog for {}: {}. " +
                        "The service continues; keys will be republished on the next start.",
                    catalog.sourceService,
                    e.message,
                )
            }
        }
    }

    private fun TranslationCatalog.toCommand() =
        RegisterCatalogCommand(
            sourceService = sourceService,
            entries =
                definitions.map { definition ->
                    CatalogEntryCommand(
                        key = definition.key,
                        description = definition.description,
                        defaultValues = definition.defaultValues,
                        locked = definition.locked,
                    )
                },
        )
}
