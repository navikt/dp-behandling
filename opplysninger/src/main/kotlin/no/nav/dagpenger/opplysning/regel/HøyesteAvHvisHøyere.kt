package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.verdier.Beløp
import java.time.LocalDate

class HøyesteAvHvisHøyere<T : Comparable<T>>(
    produserer: Opplysningstype<T>,
    vararg opplysningstyper: Opplysningstype<T>,
) : HøyesteAv<T>(produserer, *opplysningstyper) {
    override fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): T {
        val nyMax = super.kjør(opplysninger, prøvingsdato)
        if (!opplysninger.har(produserer)) return nyMax
        val eksisterende = opplysninger.finnOpplysning(produserer)
        // Egne verdier skal kunne bli lavere, for eksempel når saksbehandler endrer valg
        if (opplysninger.erEgen(eksisterende)) return nyMax
        return maxOf(eksisterende.verdi, nyMax)
    }

    override fun toString() = "${super.toString()}, bare hvis høyere enn arvet verdi"
}

@JvmName("høyesteAvInt")
fun Opplysningstype<Int>.høyesteAvHvisHøyere(vararg opplysningstype: Opplysningstype<Int>) = HøyesteAvHvisHøyere(this, *opplysningstype)

@JvmName("høyesteAvBeløp")
fun Opplysningstype<Beløp>.høyesteAvHvisHøyere(vararg opplysningstype: Opplysningstype<Beløp>) = HøyesteAvHvisHøyere(this, *opplysningstype)
