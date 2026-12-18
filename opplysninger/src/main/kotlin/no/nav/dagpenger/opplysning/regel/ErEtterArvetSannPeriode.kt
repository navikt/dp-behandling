package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import java.time.LocalDate

/**
 * Sann når [betingelse] ikke er arvet som sann ved starten av [startpunkt], men har vært arvet som sann i en periode som startet før.
 * Startpunktet er verdien til [startpunkt]. Bare arvede verdier telles,
 * slik at resultatet ikke påvirkes av det denne behandlingen selv produserer.
 */
class ErEtterArvetSannPeriode internal constructor(
    produserer: Opplysningstype<Boolean>,
    private val startpunkt: Opplysningstype<LocalDate>,
    private val betingelse: Opplysningstype<Boolean>,
) : Regel<Boolean>(produserer, listOf(startpunkt)) {
    override fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): Boolean {
        val dato = opplysninger.finnOpplysning(startpunkt).verdi
        val arvedeSanne =
            opplysninger
                .finnAlleUavhengigAvDato(betingelse)
                .filterNot { opplysninger.erEgen(it) }
                .filter { it.verdi }

        val harHattPeriodeFør = arvedeSanne.any { it.gyldighetsperiode.fraOgMed < dato }
        val erDekket = arvedeSanne.any { dato in it.gyldighetsperiode }
        return harHattPeriodeFør && !erDekket
    }

    override fun toString() = "Sjekker om $startpunkt starter etter en arvet periode hvor $betingelse er sann"
}

fun Opplysningstype<Boolean>.erEtterArvetSannPeriode(
    startpunkt: Opplysningstype<LocalDate>,
    betingelse: Opplysningstype<Boolean>,
) = ErEtterArvetSannPeriode(this, startpunkt, betingelse)
