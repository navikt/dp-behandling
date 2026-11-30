package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Regelplanlegger
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import java.time.LocalDate

/**
 * Slår opp verdi på datoen regelkjøringen evaluerer, ikke på en opplysning. Endrer verdien seg
 * mellom to regelkjøringsdatoer produseres en ny opplysning som gjelder fra den datoen, slik at
 * f.eks. satser skifter underveis i en løpende sak uten at saken må berøres proaktivt.
 */
class Tidsoppslag<T : Any> internal constructor(
    produserer: Opplysningstype<T>,
    private val block: (LocalDate) -> T,
) : Regel<T>(produserer) {
    override fun lagPlan(
        opplysninger: LesbarOpplysninger,
        plan: Regelplanlegger,
        produsenter: Map<Opplysningstype<out Any>, Regel<*>>,
        besøkt: MutableSet<Regel<*>>,
    ) {
        if (besøkt.contains(this)) return else besøkt.add(this)

        val produkt = opplysninger.finnNullableOpplysning(produserer)
        // Verdier overstyrt av saksbehandler skal ikke skrives over
        if (produkt?.kilde is Saksbehandlerkilde) return
        if (produkt == null || produkt.verdi != block(plan.regelkjøringsdato)) plan.add(this)
    }

    override fun kjør(
        opplysninger: LesbarOpplysninger,
        regelkjøringsdato: LocalDate,
    ): T = block(regelkjøringsdato)

    override fun toString() = "Slår opp gjeldende verdi for $produserer på regelkjøringsdato"
}

fun <T : Any> Opplysningstype<T>.tidsoppslag(block: (LocalDate) -> T) = Tidsoppslag(this, block)
