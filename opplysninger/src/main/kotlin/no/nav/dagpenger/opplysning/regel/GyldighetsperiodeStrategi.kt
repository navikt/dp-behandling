package no.nav.dagpenger.opplysning.regel

import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysningstype
import java.time.LocalDate

fun interface GyldighetsperiodeStrategi<T> {
    companion object {
        private val minsteMulige =
            GyldighetsperiodeStrategi<Any> { _, basertPå, _ ->
                if (basertPå.isEmpty()) return@GyldighetsperiodeStrategi Gyldighetsperiode()
                Gyldighetsperiode(
                    fraOgMed = basertPå.maxOf { it.gyldighetsperiode.fraOgMed },
                    tilOgMed = basertPå.minOf { it.gyldighetsperiode.tilOgMed },
                )
            }
        private val størsteMulige =
            GyldighetsperiodeStrategi<Any> { _, basertPå, _ ->
                if (basertPå.isEmpty()) return@GyldighetsperiodeStrategi Gyldighetsperiode()
                Gyldighetsperiode(
                    fraOgMed = basertPå.minOf { it.gyldighetsperiode.fraOgMed },
                    tilOgMed = basertPå.maxOf { it.gyldighetsperiode.tilOgMed },
                )
            }
        val egenVerdi = GyldighetsperiodeStrategi<LocalDate> { produkt, _, _ -> Gyldighetsperiode(fom = produkt) }

        @Suppress("UNCHECKED_CAST")
        fun <P> minsteMulige() = minsteMulige as GyldighetsperiodeStrategi<P>

        @Suppress("UNCHECKED_CAST")
        fun <P> størsteMulige() = størsteMulige as GyldighetsperiodeStrategi<P>

        fun <P> basertPå(opplysningstype: Opplysningstype<LocalDate>) =
            GyldighetsperiodeStrategi<P> { _, basertPå, _ ->
                val dato = basertPå.single { it.opplysningstype == opplysningstype }.verdi
                require(dato is LocalDate) { "Opplysningstype som skal brukes til å utlede gyldighetsperiode må være LocalDate" }
                Gyldighetsperiode(dato)
            }

        // Arver hele gyldighetsperioden til en navngitt avhengighet, slått opp på opplysningstype
        // (ikke posisjon i avhengerAv-listen). Brukes når en opplysning skal "låne" gyldighetsperioden
        // til én spesifikk avhengighet, uavhengig av hvilke andre opplysninger den også er avhengig av.
        fun <P> arvFra(opplysningstype: Opplysningstype<*>) =
            GyldighetsperiodeStrategi<P> { _, basertPå, _ ->
                basertPå.single { it.opplysningstype == opplysningstype }.gyldighetsperiode
            }

        // Som arvFra, men begrenser tilOgMed til det minste tilOgMed blant *alle* avhengigheter
        // (tilsvarende minsteMulige()). Uten denne begrensningen vil et resultat som strekker seg
        // uendelig frem i tid forstyrre regelmotorens fallback for å utlede prøvingsdato for senere
        // regelkjøringer (se Regelkjøring.medGyldighetsperiode/sisteTilgjengeligeDato), siden en
        // ubegrenset gyldighetsperiode aldri "avsluttes" ved et nytt faktum lenger frem i tid.
        fun <P> arvFraMedGrense(opplysningstype: Opplysningstype<*>) =
            GyldighetsperiodeStrategi<P> { _, basertPå, _ ->
                Gyldighetsperiode(
                    fraOgMed = basertPå.single { it.opplysningstype == opplysningstype }.gyldighetsperiode.fraOgMed,
                    tilOgMed = basertPå.minOf { it.gyldighetsperiode.tilOgMed },
                )
            }

        // Arver gyldighetsperioden til den grenen (hvisSann/hvisUsann) som faktisk ble valgt av
        // en tilhørende hvisSannMedResultat-regel, slått opp på opplysningstype (ikke posisjon i
        // avhengerAv-listen). Brukes når selve resultatverdien skal "låne" gyldighetsperioden til
        // den valgte grenen, i stedet for en periode utledet fra alle avhengighetene samlet.
        fun <P : Any> arvFraValgtGren(
            sjekk: Opplysningstype<Boolean>,
            hvisSann: Opplysningstype<P>,
            hvisUsann: Opplysningstype<P>,
        ) = GyldighetsperiodeStrategi<P> { _, basertPå, _ ->
            val sjekkVerdi = basertPå.single { it.opplysningstype == sjekk }.verdi as Boolean
            val valgtGren = if (sjekkVerdi) hvisSann else hvisUsann
            basertPå.single { it.opplysningstype == valgtGren }.gyldighetsperiode
        }

        fun bareFraOgMed(): GyldighetsperiodeStrategi<Boolean> =
            GyldighetsperiodeStrategi { _, basertPå, _ ->
                val fraOgMed = basertPå.minOf { it.gyldighetsperiode.fraOgMed }
                Gyldighetsperiode(fraOgMed = fraOgMed)
            }

        fun basertPåTilOgMed(sluttDato: Opplysningstype<LocalDate>): GyldighetsperiodeStrategi<Boolean> =
            GyldighetsperiodeStrategi { _, basertPå, _ ->
                val fraOgMed = basertPå.maxOf { it.gyldighetsperiode.fraOgMed }
                val tilOgMed = basertPå.single { it.opplysningstype == sluttDato }.verdi
                require(tilOgMed is LocalDate) { "Opplysningstype som skal brukes til å utlede gyldighetsperiode må være LocalDate" }
                Gyldighetsperiode(fraOgMed = fraOgMed, tilOgMed = tilOgMed)
            }
    }

    fun gyldighetsperiode(
        produkt: T,
        basertPå: List<Opplysning<*>>,
        prøvingsdato: LocalDate,
    ): Gyldighetsperiode
}
