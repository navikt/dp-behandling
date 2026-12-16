package no.nav.dagpenger.opplysning.regelkjøring

import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.trace.Span
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.regel.Regel
import java.time.LocalDate

// Forklarer hvorfor planleggingen ikke konvergerer: viser hva regelkjøringen faktisk finner (eller mangler)
// for reglene i planen på prøvingsdatoen som evalueres. Nyttig for å se *hvorfor* en regel stadig blir vurdert
// som "ikke ferdig", f.eks. en avhengighet som finnes men er erstattet eller ikke gyldig for dagen, ELLER at
// selve produktet regelen produserer stadig blir slettet/gjenskapt (samme verdi, ny id) uten å konvergere.
internal class Loopdiagnostikk(
    private val prøvingsdato: LocalDate,
    private val opplysninger: LesbarOpplysninger,
) {
    fun rapporter(feil: PlanKonvergerteIkkeException): RegelkjøringLoopException {
        Span.current().addEvent(
            "regelkjøring.loop",
            Attributes.of(
                AttributeKey.stringKey("prøvingsdato"),
                prøvingsdato.toString(),
                AttributeKey.stringArrayKey("plan"),
                feil.plan.intern.map { it.produserer.navn },
                AttributeKey.longKey("historikk"),
                feil.historikk.size.toLong(),
                AttributeKey.stringArrayKey("historiskPlan"),
                feil.historikk.flatMap { it.intern.map { regel -> regel.produserer.navn } },
            ),
        )
        return RegelkjøringLoopException(
            """Går i loop! Planlegger samme plan vi har fra før. Planlegger $prøvingsdato og vil kjøre:
            |${feil.plan.intern.joinToString("\n") { it.beskrivMedAvhengigheter() }}
            """.trimMargin(),
        ).also { Span.current().recordException(it) }
    }

    private fun Regel<*>.beskrivMedAvhengigheter(): String {
        val avhengigheter = avhengerAv.joinToString(", ") { type -> "$type=${type.beskrivOpplysning()}" }
        return "$this [produserer=$produserer=${produserer.beskrivOpplysning()}, avhengerAv: $avhengigheter]"
    }

    private fun <T : Any> Opplysningstype<T>.beskrivOpplysning(): String {
        val opplysning = opplysninger.finnNullableOpplysning(this) ?: return "mangler"
        return "${opplysning.verdi} (id=${opplysning.id}, gyldig fom=${opplysning.gyldighetsperiode.fraOgMed}, " +
            "tom=${opplysning.gyldighetsperiode.tilOgMed}, utledetAv=${opplysning.utledetAv?.opplysninger?.map { it.id }}, " +
            "erstatter=${opplysning.erstatter?.id})"
    }
}
