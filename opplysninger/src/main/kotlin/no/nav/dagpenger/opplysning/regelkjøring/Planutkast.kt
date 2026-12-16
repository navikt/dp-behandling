package no.nav.dagpenger.opplysning.regelkjøring

import io.github.oshai.kotlinlogging.KotlinLogging
import no.nav.dagpenger.opplysning.regel.Ekstern
import no.nav.dagpenger.opplysning.regel.Regel

class Planutkast {
    private val inkludert = mutableSetOf<Regel<*>>()
    private val utsatt = mutableSetOf<Regel<*>>()

    fun inkluder(regel: Regel<*>) {
        inkludert.add(regel)
    }

    fun erInkludert(regel: Regel<*>) = regel in inkludert

    fun utsett(regel: Regel<*>) {
        utsatt.add(regel)
    }

    fun erUtsatt(regel: Regel<*>): Boolean {
        val planlagtBehov = regel is Ekstern<*> && erInkludert(regel)
        return regel in utsatt || planlagtBehov
    }

    fun ferdigstill(): Produksjonsplan {
        val (ekstern, intern) = inkludert.partition { it is Ekstern<*> }

        // Om en regel avhenger av en opplysningstype som en ANNEN regel i samme runde produserer,
        // planlegger vi den samme regelen på nytt senere (etter at avhengigheten faktisk er
        // oppdatert) i stedet for å kjøre den nå mot en verdi som er i ferd med å bli erstattet.
        val planlagt = intern.map { it.produserer }.toSet()
        val (kanKjøres, måVente) = intern.partition { it.avhengerAv.none { avhengighet -> avhengighet in planlagt } }

        return Produksjonsplan(ekstern = ekstern.toSet(), intern = kanKjøres.toSet()).also {
            if (måVente.isNotEmpty()) {
                logger.debug {
                    "Utsetter ${måVente.size} regler til neste runde, siden de avhenger av opplysninger " +
                        "som produseres i samme runde: ${måVente.joinToString { it.produserer.navn }}"
                }
            }
        }
    }

    private companion object {
        val logger = KotlinLogging.logger {}
    }
}
