package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.regelkjøring.Regelplanlegger
import java.time.LocalDate

class HvisSannMedResultat<T : Any>(
    produserer: Opplysningstype<T>,
    private val sjekk: Opplysningstype<Boolean>,
    private val hvisSann: Opplysningstype<T>,
    private val hvisUsann: Opplysningstype<T>,
) : Regel<T>(produserer, listOf(sjekk, hvisSann, hvisUsann)) {
    override fun lagPlan(
        opplysninger: LesbarOpplysninger,
        plan: Regelplanlegger,
        produsenter: Map<Opplysningstype<out Any>, Regel<*>>,
        besøkt: MutableSet<Regel<*>>,
    ) {
        if (besøkt.contains(this)) return else besøkt.add(this)

        if (opplysninger.har(produserer)) {
            // Deleger til Regel sin logikk for endringer
            besøkt.remove(this)
            return super.lagPlan(opplysninger, plan, produsenter, besøkt)
        }

        lagPlanForValgtGren(opplysninger, plan, produsenter, besøkt)
    }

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

    override fun lagPlanNårAvhengerErErstattet(
        opplysninger: LesbarOpplysninger,
        plan: Regelplanlegger,
        produsenter: Map<Opplysningstype<out Any>, Regel<*>>,
        besøkt: MutableSet<Regel<*>>,
    ) {
        lagPlanForValgtGren(opplysninger, plan, produsenter, besøkt)
    }

    private fun lagPlanForValgtGren(
        opplysninger: LesbarOpplysninger,
        plan: Regelplanlegger,
        produsenter: Map<Opplysningstype<out Any>, Regel<*>>,
        besøkt: MutableSet<Regel<*>>,
    ) {
        // Produsenten kan mangle midlertidig når regelsettet ikke kan kjøre (f.eks. fordi søknadId er endret
        // og det utledede er skjult). Da planlegges regelen først når avhengigheten kan beregnes igjen.
        if (opplysninger.mangler(sjekk)) {
            produsenter[sjekk]?.lagPlan(opplysninger, plan, produsenter, besøkt)
            return
        }

        val sjekkVerdi = opplysninger.finnOpplysning(sjekk).verdi
        val valgtGren = if (sjekkVerdi) hvisSann else hvisUsann

        if (opplysninger.mangler(valgtGren)) {
            produsenter[valgtGren]?.lagPlan(opplysninger, plan, produsenter, besøkt)
            return
        }

        plan.add(this)
    }

    override fun erKlarTilKjøring(opplysninger: LesbarOpplysninger): Boolean {
        if (opplysninger.mangler(sjekk)) return false
        return opplysninger.har(if (opplysninger.finnOpplysning(sjekk).verdi) hvisSann else hvisUsann)
    }

    override fun toString() = "Hvis $sjekk er sann, returner $hvisSann, ellers returner $hvisUsann"
}

fun <T : Any> Opplysningstype<T>.hvisSannMedResultat(
    sjekk: Opplysningstype<Boolean>,
    hvisSann: Opplysningstype<T>,
    hvisUsann: Opplysningstype<T>,
) = HvisSannMedResultat(this, sjekk, hvisSann, hvisUsann)
