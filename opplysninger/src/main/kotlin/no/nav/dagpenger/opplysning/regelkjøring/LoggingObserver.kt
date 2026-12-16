package no.nav.dagpenger.opplysning.regelkjøring

import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

internal object LoggingObserver : RegelkjøringObserver {
    override fun evaluertPeriode(rapport: Regelkjøringsrapport) {
        if (rapport.prøvingsdato.size > 365) {
            logger.warn { "Kjørte på mer enn 365 datoer. Antall: ${rapport.prøvingsdato.size}" }
        }
        logger.info {
            """Kjørte ${rapport.kjørteRegler.size} regler for følgende datoer: ${rapport.prøvingsdato.joinToString(", ")}
            |Regler:
            |${rapport.kjørteRegler.joinToString("\n") { "- $it" }}
            """.trimMargin()
        }
    }
}
