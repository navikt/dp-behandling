package no.nav.dagpenger.opplysning.regelkjøring

import no.nav.dagpenger.opplysning.Forretningsprosess
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.regel.Regel
import java.time.LocalDate

interface Planlegger {
    fun planlegg(): Produksjonsplan
}

// Planlegger for én prøvingsdato. Viewet på opplysningene er live, så hvert kall til planlegg()
// ser resultatet av reglene som er kjørt siden forrige kall.
internal class Dagsplanlegger(
    private val regelverksdato: LocalDate,
    prøvingsdato: LocalDate,
    opplysninger: Opplysninger,
    private val forretningsprosess: Forretningsprosess,
) : Planlegger {
    private val opplysningerPåPrøvingsdato = opplysninger.forDato(prøvingsdato)

    override fun planlegg(): Produksjonsplan {
        val produsenter = forretningsprosess.produsenter(regelverksdato, opplysningerPåPrøvingsdato)
        val ønsketResultat = forretningsprosess.ønsketResultat(opplysningerPåPrøvingsdato)

        val utkast = Planutkast()
        val besøkt = mutableSetOf<Regel<*>>()

        ønsketResultat
            .mapNotNull { produsenter[it] }
            .forEach { produsent ->
                produsent.lagPlan(opplysningerPåPrøvingsdato, utkast, produsenter, besøkt)
            }

        return utkast.ferdigstill()
    }
}
