package no.nav.dagpenger.opplysning.regel.dato

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.regel.Planvalg
import no.nav.dagpenger.opplysning.regel.Regel
import java.time.LocalDate

class DagensDato internal constructor(
    produserer: Opplysningstype<LocalDate>,
) : Regel<LocalDate>(produserer) {
    override fun planvalg(opplysninger: LesbarOpplysninger): Planvalg {
        if (opplysninger.mangler(produserer)) return Planvalg.INKLUDER

        // Sjekk om dagens dato har endret seg siden sist
        val erUendret = LocalDate.now().isEqual(opplysninger.finnOpplysning(produserer).verdi)
        return if (erUendret) Planvalg.INKLUDER else Planvalg.UTELAT
    }

    override fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): LocalDate = LocalDate.now()

    override fun toString() = "Fastsetter $produserer til dagens dato"
}

val Opplysningstype<LocalDate>.finnDagensDato get() = DagensDato(this)
