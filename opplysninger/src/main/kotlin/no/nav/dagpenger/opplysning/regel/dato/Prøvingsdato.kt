package no.nav.dagpenger.opplysning.regel.dato

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.regel.Regel
import java.time.LocalDate

class Prøvingsdato internal constructor(
    produserer: Opplysningstype<LocalDate>,
    private val dato: Opplysningstype<LocalDate>,
) : Regel<LocalDate>(produserer, listOf(dato)) {
    override fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ) = opplysninger.finnOpplysning(dato).verdi

    override fun toString() = "Fastsetter $produserer med verdi $dato og gyldighetsperiode fom $dato"

    // Hvis avhengigheten (f.eks. Søknadstidspunkt) er
    // erstattet, betyr ikke det nødvendigvis at en replanlegging faktisk vil endre noe for DENNE
    // dagen. Siden produktet får sin gyldighetsperiode fra egen verdi (GyldighetsperiodeStrategi.
    // egenVerdi, dvs. fom = produsert verdi), vil en ny kandidatverdi som ligger ETTER dagen som
    // evalueres ALDRI dekke den dagen - og regelen ville da bli replanlagt for alltid uten å
    // konvergere (se RegelkjøringLoopException). Vi "kikker" derfor på hva regelen faktisk ville
    // produsert, og lar replanleggingen gå sin vante gang bare hvis kandidaten kan dekke dagen.
    override fun skalBeregnesPåNytt(opplysninger: LesbarOpplysninger): Boolean {
        val gjelderFor = opplysninger.gjelderFor ?: return true
        // Avhengigheten kan mangle midlertidig: når saksbehandler endrer søknadId skjules alt som er
        // utledet av den, og søknadstidspunkt beregnes på nytt i samme runde. Da er det ingenting å kikke på.
        val kandidat = opplysninger.finnNullableOpplysning(dato)?.verdi
        // Kandidaten kan uansett aldri dekke dagen som evalueres - behold eksisterende,
        // fortsatt gyldige produkt i stedet for å replanlegge i det uendelige.
        return kandidat != null && !kandidat.isAfter(gjelderFor)
    }
}

fun Opplysningstype<LocalDate>.prøvingsdato(dato: Opplysningstype<LocalDate>) = Prøvingsdato(this, dato)
