package no.nav.dagpenger.opplysning.regelkjøring

import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.trace.Span

internal object TracingObserver : RegelkjøringObserver {
    override fun evaluertPeriode(rapport: Regelkjøringsrapport) {
        val span = Span.current()
        span.setAttribute("regelkjøring.kjørteRegler", rapport.kjørteRegler.joinToString { it.toString() })
        span.addEvent(
            "regelkjøring.resultat",
            Attributes.of(
                AttributeKey.stringArrayKey("prøvingsdato"),
                rapport.prøvingsdato.map { it.toString() },
                AttributeKey.stringArrayKey("kjørteRegler"),
                rapport.kjørteRegler.map { it.toString() },
                AttributeKey.longKey("antallKjørteRegler"),
                rapport.kjørteRegler.size.toLong(),
                AttributeKey.longKey("antallDatoer"),
                rapport.prøvingsdato.size.toLong(),
                AttributeKey.longKey("mangler"),
                rapport.mangler.size.toLong(),
                AttributeKey.longKey("fjernet"),
                rapport.fjernet.size.toLong(),
            ),
        )
    }
}
