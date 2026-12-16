package no.nav.dagpenger.opplysning.regelkjøring

import io.opentelemetry.api.GlobalOpenTelemetry
import no.nav.dagpenger.opplysning.Forretningsprosess
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.medSpan
import no.nav.dagpenger.opplysning.regel.Regel
import java.time.LocalDate

typealias Informasjonsbehov = Map<Opplysningstype<*>, Set<Opplysning<*>>>

class Regelkjøring(
    private val regelverksdato: LocalDate,
    private val prøvingsperiode: Prøvingsdatoer,
    private val opplysninger: Opplysninger,
    private val forretningsprosess: Forretningsprosess,
) {
    private val observatører: MutableSet<RegelkjøringObserver> = mutableSetOf(LoggingObserver, TracingObserver)

    // Setter opp hvilke regler som skal gjelde
    private val gjeldendeRegler get() = forretningsprosess.gjeldendeRegler(regelverksdato)
    private val prøvingsdatoRegelkjøring = PrøvingsdatoRegelkjøring(regelverksdato, opplysninger, forretningsprosess)

    init {
        val duplikateRegler = gjeldendeRegler.groupBy { it.produserer }.filter { it.value.size > 1 }

        require(duplikateRegler.isEmpty()) {
            "Regelsett inneholder flere regler som produserer samme opplysningstype. " +
                "Regler: ${duplikateRegler.map { it.key.navn }}."
        }
    }

    fun leggTilObservatør(observer: RegelkjøringObserver) {
        observatører.add(observer)
    }

    fun evaluer(): Regelkjøringsrapport =
        tracer.medSpan("regelkjøring.evaluer", mapOf("regelverksdato" to regelverksdato.toString())) {
            evaluerPrøvingsperiode(prøvingsperiode).also { rapport ->
                observatører.forEach { it.evaluertPeriode(rapport) }
            }
        }

    private fun evaluerPrøvingsperiode(prøvingsdatoer: Prøvingsdatoer): Regelkjøringsrapport =
        sequence {
            for (dato in prøvingsdatoer) {
                val rapport =
                    prøvingsdatoRegelkjøring.kjørFor(dato).also { rapport ->
                        observatører.forEach { it.evaluert(rapport, opplysninger, opplysninger.kunEgne.forDato(dato)) }
                    }
                yield(rapport)

                // Om en dag sier den har behov må de løses før vi kan videre til neste dag
                if (rapport.informasjonsbehov.isNotEmpty()) return@sequence
            }
        }.reduce(Regelkjøringsrapport::plus)

    private companion object {
        private val tracer = GlobalOpenTelemetry.getTracer(Regelkjøring::class.java.name)
    }
}

data class Regelkjøringsrapport(
    val kjørteRegler: Set<Regel<*>>,
    val mangler: Set<Opplysningstype<*>>,
    val informasjonsbehov: Informasjonsbehov,
    val fjernet: Set<Opplysning<*>>,
    val prøvingsdato: List<LocalDate>,
) {
    fun manglerOpplysninger(): Boolean = mangler.isNotEmpty()

    fun erFerdig(): Boolean = !manglerOpplysninger()

    operator fun plus(other: Regelkjøringsrapport): Regelkjøringsrapport =
        Regelkjøringsrapport(
            kjørteRegler = this.kjørteRegler + other.kjørteRegler,
            mangler = this.mangler + other.mangler,
            informasjonsbehov = this.informasjonsbehov + other.informasjonsbehov,
            fjernet = this.fjernet + other.fjernet,
            prøvingsdato = this.prøvingsdato + other.prøvingsdato,
        )
}

interface RegelkjøringObserver {
    fun evaluert(
        rapport: Regelkjøringsrapport,
        alleOpplysninger: LesbarOpplysninger,
        aktiveOpplysninger: LesbarOpplysninger,
    ) {}

    // Kalles én gang per evaluer(), med samlet rapport for hele prøvingsperioden
    fun evaluertPeriode(rapport: Regelkjøringsrapport) {}
}

class RegelkjøringLoopException(
    message: String,
) : Exception(message)
