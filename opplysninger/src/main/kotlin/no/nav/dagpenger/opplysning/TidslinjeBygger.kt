package no.nav.dagpenger.opplysning

import java.time.LocalDate
import java.time.LocalDate.MAX
import java.time.LocalDate.MIN

data class PeriodisertVerdi<T>(
    val fraOgMed: LocalDate,
    var tilOgMed: LocalDate = MAX,
    val verdi: T,
)

typealias Tidslinje<T> = List<PeriodisertVerdi<T>>

class TidslinjeBygger<T : Any>(
    private val opplysninger: Collection<Opplysning<T>>,
) {
    val sortertOpplysninger = opplysninger.sortedBy { it.gyldighetsperiode.fraOgMed }

    fun medLikVerdi(default: T? = null) = lagPeriode { opplysninger -> opplysninger.singleOrNull()?.verdi ?: default }

    fun lagPeriode(
        slåSammen: Boolean = true,
        evaluerVerdi: (Collection<Opplysning<T>>) -> T?,
    ): Tidslinje<T> = lagPeriode(slåSammen, emptyList<PeriodisertVerdi<Unit>>()) { _, påDato -> evaluerVerdi(påDato) }

    /**
     * Fletter tidslinjene til opplysningene med en [krav]-tidslinje. Periodegrensene er grensene i begge,
     * og evaluatoren får kravet som gjelder ved periodens start sammen med opplysningene som gjelder da.
     */
    fun <K> lagPeriode(
        slåSammen: Boolean = true,
        krav: Tidslinje<K>,
        evaluerVerdi: (K?, Collection<Opplysning<T>>) -> T?,
    ): Tidslinje<T> {
        if (opplysninger.isEmpty()) return emptyList()

        val perioder: Sequence<PeriodisertVerdi<T>> =
            skjæringsdatoer(krav).zipWithNext().mapNotNull { (start, slutt) ->
                val sluttdato = if (slutt == MAX) MAX else slutt.minusDays(1)

                val kravPåDato = krav.firstOrNull { start in it.fraOgMed..it.tilOgMed }?.verdi
                val verdi = evaluerVerdi(kravPåDato, verdierPåSkjæringsdato(start))
                if (verdi == null) return@mapNotNull null
                PeriodisertVerdi(start, sluttdato, verdi)
            }

        return if (slåSammen) {
            slåSammenLike(perioder)
        } else {
            perioder.toList()
        }
    }

    private fun verdierPåSkjæringsdato(start: LocalDate): List<Opplysning<T>> =
        sortertOpplysninger.filter { it.gyldighetsperiode.inneholder(start) }

    // Periodegrensene er der opplysninger eller krav begynner, og dagen etter de slutter
    private fun skjæringsdatoer(krav: Tidslinje<*>): Sequence<LocalDate> {
        val fraOpplysninger = opplysninger.asSequence().flatMap { it.gyldighetsperiode.grenser() }
        val fraKrav = krav.asSequence().flatMap { grenser(it.fraOgMed, it.tilOgMed) }

        return (fraOpplysninger + fraKrav)
            .distinct()
            .filterNot { it.isEqual(MIN) } // Fjerner MIN som er default verdi
            .sorted()
    }

    private fun Gyldighetsperiode.grenser() = grenser(fraOgMed, tilOgMed)

    private fun grenser(
        fraOgMed: LocalDate,
        tilOgMed: LocalDate,
    ) = sequenceOf(fraOgMed, tilOgMed.nesteDag())

    // Legg til en dag for emulere endExclusive som gjør zipWithNext enklere
    private fun LocalDate.nesteDag(): LocalDate = if (this.isEqual(MAX)) this else this.plusDays(1)

    private fun slåSammenLike(perioder: Sequence<PeriodisertVerdi<T>>): MutableList<PeriodisertVerdi<T>> {
        val resultat = mutableListOf<PeriodisertVerdi<T>>()

        for (neste in perioder) {
            val siste = resultat.lastOrNull()
            val sistePeriode = siste?.let { Gyldighetsperiode(it.fraOgMed, it.tilOgMed) }
            val nestePeriode = Gyldighetsperiode(neste.fraOgMed, neste.tilOgMed)

            if (siste != null && siste.verdi == neste.verdi && sistePeriode!!.tilstøter(nestePeriode)) {
                resultat[resultat.lastIndex] = siste.copy(tilOgMed = neste.tilOgMed)
            } else {
                resultat.add(neste)
            }
        }

        return resultat
    }
}
