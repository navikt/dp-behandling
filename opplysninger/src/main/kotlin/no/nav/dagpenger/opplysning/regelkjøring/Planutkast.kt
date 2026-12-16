package no.nav.dagpenger.opplysning.regelkjøring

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

        return Produksjonsplan(ekstern = ekstern.toSet(), intern = intern.toSet())
    }
}
