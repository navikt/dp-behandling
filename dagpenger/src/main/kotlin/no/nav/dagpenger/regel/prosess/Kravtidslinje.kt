package no.nav.dagpenger.regel.prosess

import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.PeriodisertVerdi
import no.nav.dagpenger.opplysning.Regelverk
import no.nav.dagpenger.opplysning.Tidslinje
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger
import java.time.LocalDate

/** Vilkårene som må være oppfylt for at det skal være rett på en gitt dato. */
data class Krav(
    val vilkår: Set<Opplysningstype<Boolean>>,
) {
    /** `null` hvis noen av vilkårene ikke er vurdert ennå. */
    fun erOppfylt(utfallPåDato: Collection<Opplysning<Boolean>>): Boolean? {
        if (utfallPåDato.isEmpty()) return null
        val relevante = utfallPåDato.filter { it.opplysningstype in vilkår }
        val harVurdertAlle = relevante.map { it.opplysningstype }.containsAll(vilkår)
        if (!harVurdertAlle) return null
        return relevante.all { it.verdi }
    }
}

/**
 * Hvilke vilkår som kreves når. Vilkår kommer og går over tid, så kravet vurderes på hver dato hvor noe i
 * behandlingen endrer seg, og sammenhengende perioder med samme krav slås sammen.
 */
class Kravtidslinje private constructor(
    val perioder: Tidslinje<Krav>,
) {
    val vilkår: Set<Opplysningstype<Boolean>> = perioder.flatMap { it.verdi.vilkår }.toSet()

    fun kravPå(dato: LocalDate): Krav? = perioder.firstOrNull { dato in it.fraOgMed..it.tilOgMed }?.verdi

    companion object {
        fun fra(
            regelverk: Regelverk,
            opplysninger: LesbarOpplysninger,
        ): Kravtidslinje {
            val krav =
                skjæringsdatoer(opplysninger).sorted().map { dato ->
                    dato to Krav(regelverk.relevanteVilkår(opplysninger, dato).mapNotNull { it.utfall }.toSet())
                }
            return Kravtidslinje(slåSammenLike(krav))
        }

        private fun skjæringsdatoer(opplysninger: LesbarOpplysninger): List<LocalDate> =
            opplysninger
                .somListe()
                .filter { it.opplysningstype != KravPåDagpenger.harLøpendeRett }
                .flatMap {
                    val til = it.gyldighetsperiode.tilOgMed
                    listOf(it.gyldighetsperiode.fraOgMed, if (til == LocalDate.MAX) til else til.plusDays(1))
                }.filter { it != LocalDate.MIN && it != LocalDate.MAX }
                .distinct()

        private fun slåSammenLike(krav: List<Pair<LocalDate, Krav>>): Tidslinje<Krav> =
            krav
                .mapIndexed { index, (dato, kravPåDato) ->
                    val slutt = krav.getOrNull(index + 1)?.first?.minusDays(1) ?: LocalDate.MAX
                    PeriodisertVerdi(dato, slutt, kravPåDato)
                }.fold(emptyList()) { slåttSammen, neste ->
                    val forrige = slåttSammen.lastOrNull()
                    if (forrige != null && forrige.verdi == neste.verdi) {
                        slåttSammen.dropLast(1) + forrige.copy(tilOgMed = neste.tilOgMed)
                    } else {
                        slåttSammen + neste
                    }
                }
    }
}
