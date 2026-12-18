package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import java.time.LocalDate

/**
 * Sann når [betingelse] ikke er arvet som sann på [dato], men har vært arvet som sann i en periode som startet før [dato].
 * Bare arvede verdier telles, slik at resultatet ikke påvirkes av det denne behandlingen selv produserer.
 */
class ErEtterArvetSannPeriode internal constructor(
    produserer: Opplysningstype<Boolean>,
    private val dato: Opplysningstype<LocalDate>,
    private val betingelse: Opplysningstype<Boolean>,
) : Regel<Boolean>(produserer, listOf(dato)) {
    override fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): Boolean {
        val dato = opplysninger.finnOpplysning(dato).verdi
        val arvedeSanne =
            opplysninger
                .finnAlleUavhengigAvDato(betingelse)
                .filterNot { opplysninger.erEgen(it) }
                .filter { it.verdi }

        val harHattPeriodeFør = arvedeSanne.any { it.gyldighetsperiode.fraOgMed < dato }
        val erDekket = arvedeSanne.any { dato in it.gyldighetsperiode }
        return harHattPeriodeFør && !erDekket
    }

    override fun toString() = "Sjekker om $dato er etter en arvet periode hvor $betingelse er sann"
}

fun Opplysningstype<Boolean>.erEtterArvetSannPeriode(
    dato: Opplysningstype<LocalDate>,
    betingelse: Opplysningstype<Boolean>,
) = ErEtterArvetSannPeriode(this, dato, betingelse)
