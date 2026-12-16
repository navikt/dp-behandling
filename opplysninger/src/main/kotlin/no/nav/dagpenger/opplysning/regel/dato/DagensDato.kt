package no.nav.dagpenger.opplysning.regel.dato

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.regel.Regel
import no.nav.dagpenger.opplysning.regelkjøring.Regelplanlegger
import java.time.LocalDate

class DagensDato internal constructor(
    produserer: Opplysningstype<LocalDate>,
) : Regel<LocalDate>(produserer) {
    override fun lagPlan(
        opplysninger: LesbarOpplysninger,
        plan: Regelplanlegger,
        produsenter: Map<Opplysningstype<out Any>, Regel<*>>,
        besøkt: MutableSet<Regel<*>>,
    ) {
        val dagensDato = LocalDate.now()
        if (opplysninger.mangler(produserer)) {
            plan.add(this)
            return
        }

        // Sjekk om dagens dato har endret seg siden sist
        val dag = opplysninger.finnOpplysning(produserer).verdi
        if (dagensDato.isEqual(dag)) {
            plan.add(this)
        }
    }

    override fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): LocalDate = LocalDate.now()

    override fun toString() = "Fastsetter $produserer til dagens dato"
}

val Opplysningstype<LocalDate>.finnDagensDato get() = DagensDato(this)
