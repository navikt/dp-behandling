package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import java.time.LocalDate

class HvisSannMedResultat<T : Any>(
    produserer: Opplysningstype<T>,
    private val sjekk: Opplysningstype<Boolean>,
    private val hvisSann: Opplysningstype<T>,
    private val hvisUsann: Opplysningstype<T>,
) : Regel<T>(produserer, listOf(sjekk, hvisSann, hvisUsann)) {
    // Bare sjekken og grenen den velger er relevante, ikke begge grenene
    override fun relevanteAvhengigheter(opplysninger: LesbarOpplysninger): List<Opplysningstype<out Any>> {
        if (opplysninger.mangler(sjekk)) return listOf(sjekk)
        return listOf(sjekk, valgtGren(opplysninger))
    }

    private fun valgtGren(opplysninger: LesbarOpplysninger) = if (opplysninger.finnOpplysning(sjekk).verdi) hvisSann else hvisUsann

    override fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): T {
        val sjekk = opplysninger.finnOpplysning(sjekk).verdi

        return if (sjekk) {
            opplysninger.finnOpplysning(hvisSann).verdi
        } else {
            opplysninger.finnOpplysning(hvisUsann).verdi
        }
    }

    override fun erKlarTilKjøring(opplysninger: LesbarOpplysninger): Boolean {
        if (opplysninger.mangler(sjekk)) return false
        return opplysninger.har(valgtGren(opplysninger))
    }

    override fun toString() = "Hvis $sjekk er sann, returner $hvisSann, ellers returner $hvisUsann"
}

fun <T : Any> Opplysningstype<T>.hvisSannMedResultat(
    sjekk: Opplysningstype<Boolean>,
    hvisSann: Opplysningstype<T>,
    hvisUsann: Opplysningstype<T>,
) = HvisSannMedResultat(this, sjekk, hvisSann, hvisUsann)
