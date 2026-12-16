package no.nav.dagpenger.opplysning.regelkjøring

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.regel.Regel

data class Produksjonsplan(
    val ekstern: Set<Regel<*>>,
    // Avhengighetsrekkefølge: en regel kan avhenge av regler før den i planen, så rekkefølgen må bevares
    val intern: List<Regel<*>>,
) {
    val skalKjøres: Boolean get() = intern.isNotEmpty()

    val trenger: Set<Opplysningstype<*>> = ekstern.map { it.produserer }.toSet()

    fun informasjonsbehov(opplysninger: LesbarOpplysninger): Informasjonsbehov =
        ekstern
            .associate { it.produserer to it.avhengerAv }
            .filter { (_, avhengigheter) ->
                // Finn bare opplysninger hvor alle avhengigheter er tilfredsstilt
                avhengigheter.all { opplysninger.har(it) }
            }.mapValues { (_, avhengigheter) ->
                // Finn verdien av avhengighetene
                avhengigheter.map { opplysninger.finnOpplysning(it) }.toSet()
            }
}
