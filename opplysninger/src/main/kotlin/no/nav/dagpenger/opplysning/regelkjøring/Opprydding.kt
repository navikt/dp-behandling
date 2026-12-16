package no.nav.dagpenger.opplysning.regelkjøring

import no.nav.dagpenger.opplysning.Avhengighetsgraf
import no.nav.dagpenger.opplysning.Forretningsprosess
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.Systemkilde
import no.nav.dagpenger.opplysning.regel.Regel
import java.time.LocalDate

internal class Opprydding(
    regelverksdato: LocalDate,
    private val forretningsprosess: Forretningsprosess,
    private val opplysninger: Opplysninger,
) {
    private val avhengighetsgraf = Avhengighetsgraf(forretningsprosess.gjeldendeRegler(regelverksdato))

    // Fjerner utledede opplysninger som ikke brukes for å produsere ønsket resultat.
    // Guard: Ikke fjern noe når det finnes uløste informasjonsbehov, fordi ønsketResultat
    // kan være ufullstendig (regelsett med skalKjøres=false pga manglende data).
    fun fjernUtlededeSomIkkeTrengs(
        prøvingsdato: LocalDate,
        eksterneRegler: Set<Regel<*>>,
    ) {
        if (eksterneRegler.isNotEmpty()) return

        val ønsketResultat = forretningsprosess.ønsketResultat(opplysninger.forDato(prøvingsdato))
        val brukteOpplysninger = avhengighetsgraf.nødvendigeOpplysninger(opplysninger, ønsketResultat)

        opplysninger.fjernHvis {
            val opplysningFraSaksbehandler = it.kilde is Saksbehandlerkilde
            val opplysningFraHendelse = it.kilde is Systemkilde
            val trengsIkke = it.opplysningstype !in brukteOpplysninger
            val tilhørerDenneRegelkjøringen = it.gyldighetsperiode.fraOgMed >= prøvingsdato || it.behandletVed == prøvingsdato

            if (opplysningFraSaksbehandler || opplysningFraHendelse) return@fjernHvis false

            trengsIkke && tilhørerDenneRegelkjøringen
        }
    }
}
