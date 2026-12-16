package no.nav.dagpenger.opplysning.regelkjøring

import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.regel.Regel
import java.time.LocalDate

internal class RegelkjøringException(
    val regel: Regel<*>,
    override val cause: Throwable?,
) : RuntimeException(cause)

// Kjører og legger til én regel i gangen (ikke samlet etter at hele runden er beregnet).
// Viewet leser gjennom (live) til `opplysninger`, så resultatet av regel N er synlig for
// regel N+1 i samme runde med en gang det er lagt til. Rekkefølgen i planen er viktig: en regel
// kan avhenge av en regel som er planlagt før den i samme plan (f.eks. når inndata er erstattet).
internal class Regelkjører(
    private val prøvingsdato: LocalDate,
    private val opplysninger: Opplysninger,
) {
    private val opplysningerPåPrøvingsdato = opplysninger.forDato(prøvingsdato)

    fun kjør(plan: Produksjonsplan): List<Regel<*>> =
        plan.intern
            // Sequence, slik at hver regel vurderes først når forrige er kjørt og lagt til.
            .asSequence()
            // Tidligere regler i samme runde kan ha gjort inndata ugyldig. Da planlegges regelen på nytt neste runde.
            // TODO: Ingen test eller plan treffer denne guarden. Finn ut om den trengs, eller om den bør fjernes/kaste feil.
            .filter { it.erKlarTilKjøring(opplysningerPåPrøvingsdato) }
            .onEach { kjørOgLeggTilProdukt(it) }
            .toList()

    private fun <T : Any> kjørOgLeggTilProdukt(regel: Regel<T>) {
        try {
            val produkt = regel.lagProdukt(opplysningerPåPrøvingsdato, prøvingsdato).medGyldighetsperiode()
            opplysninger.leggTil(produkt)
        } catch (e: IllegalArgumentException) {
            throw RegelkjøringException(regel, e)
        }
    }

    // Ubegrensede perioder (f.eks. fra Utgangspunkt-regler) begrenses alltid til å starte fra prøvingsdatoen.
    // Overlapp med eksisterende perioder håndteres av utenErstattet ved lesing.
    private fun <T : Any> Opplysning<T>.medGyldighetsperiode(): Opplysning<T> =
        if (this.gyldighetsperiode.erUbegrenset) {
            this.medGyldighetsperiode(Gyldighetsperiode(prøvingsdato))
        } else {
            this
        }
}
