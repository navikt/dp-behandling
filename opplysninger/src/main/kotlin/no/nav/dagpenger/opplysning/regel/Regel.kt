package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Hypotese
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Utledning
import java.time.LocalDate

abstract class Regel<T : Any> internal constructor(
    internal val produserer: Opplysningstype<T>,
    avhengerAv: Collection<Opplysningstype<*>> = emptyList(),
) {
    // Rekkefølgen har ingen betydning, og duplikater skal ikke telle dobbelt
    internal val avhengerAv: Set<Opplysningstype<*>> = avhengerAv.toSet()

    init {
        require(avhengerAv.none { it == produserer }) {
            "Regel ${this::class.java.simpleName} kan ikke produsere samme opplysning ${produserer.navn} den er avhengig av"
        }
    }

    internal open fun planvalg(opplysninger: LesbarOpplysninger): Planvalg = Planvalg.TRAVERSER

    // Avhengighetene som faktisk gjelder gitt opplysningene. Brukes til planlegging, klarhet og utledning.
    // avhengerAv er den statiske grafen; denne kan være en delmengde (f.eks. bare valgt gren).
    internal open fun avhengigheter(opplysninger: LesbarOpplysninger): Set<Opplysningstype<*>> = avhengerAv

    // Om et utdatert produkt skal beregnes på nytt. Kan overstyres for å unngå replanlegging som aldri konvergerer.
    internal open fun skalBeregnesPåNytt(opplysninger: LesbarOpplysninger): Boolean = true

    // Tidligere regler i samme runde kan ha gjort inndata ugyldig (f.eks. via tombstones). Da planlegges regelen på nytt neste runde.
    internal open fun erKlarTilKjøring(opplysninger: LesbarOpplysninger) =
        avhengigheter(opplysninger).let { opplysninger.finnFlere(it).size == it.size }

    abstract override fun toString(): String

    protected abstract fun kjør(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): T

    fun produserer(opplysningstype: Opplysningstype<*>) = produserer.er(opplysningstype)

    internal fun lagProdukt(
        opplysninger: LesbarOpplysninger,
        prøvingsdato: LocalDate,
    ): Opplysning<T> {
        if (avhengerAv.isEmpty()) {
            val produkt = kjør(opplysninger, prøvingsdato)
            return Faktum(produserer, produkt)
        }

        val basertPå = opplysninger.finnFlere(avhengigheter(opplysninger))

        val produkt = kjør(opplysninger, prøvingsdato)
        val erAlleFaktum = basertPå.all { it is Faktum<*> }
        val utledetAv = Utledning(this, basertPå)
        val gyldighetsperiode = produserer.gyldighetsperiode(produkt, basertPå, prøvingsdato)

        return when (erAlleFaktum) {
            true -> Faktum(opplysningstype = produserer, verdi = produkt, utledetAv = utledetAv, gyldighetsperiode = gyldighetsperiode)
            false -> Hypotese(opplysningstype = produserer, verdi = produkt, utledetAv = utledetAv, gyldighetsperiode = gyldighetsperiode)
        }
    }
}
