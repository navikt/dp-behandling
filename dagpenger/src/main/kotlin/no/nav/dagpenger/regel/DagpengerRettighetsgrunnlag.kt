package no.nav.dagpenger.regel

import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.LesbarOpplysninger.Filter.Egne
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.Rettighetsgrunnlag
import no.nav.dagpenger.opplysning.Rettighetsgrunnlagperiode
import no.nav.dagpenger.regel.regelsett.vilkår.Eksport
import no.nav.dagpenger.regel.regelsett.vilkår.Etablering
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Permittering
import no.nav.dagpenger.regel.regelsett.vilkår.PermitteringFraFiskeindustrien
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype
import no.nav.dagpenger.regel.regelsett.vilkår.Utdanning
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.oppfyllerKravetTilVerneplikt
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt
import java.time.LocalDate

/**
 * Flere kan gjelde samtidig, f.eks. verneplikt og permittering fra fiskeindustrien.
 * Etablering, utdanning og eksport kommer i tillegg til grunnlaget som gir rett, og endrer ikke [Ordinær].
 */
enum class DagpengerRettighetsgrunnlag : Rettighetsgrunnlag {
    Ordinær,
    Verneplikt,
    Permittering,
    PermitteringFiskeindustri,
    Lønnsgaranti,
    Etablering,
    Utdanning,
    Eksport,
    ;

    override val navn: String get() = name
}

private class Grunnlagsdefinisjon(
    val grunnlag: DagpengerRettighetsgrunnlag,
    val avhengerAv: List<Opplysningstype<Boolean>>,
    val gjelder: (LesbarOpplysninger) -> Boolean,
)

private fun LesbarOpplysninger.brukerVerneplikt() = erSann(oppfyllerKravetTilVerneplikt) && erSann(skalBrukeVerneplikt)

private fun LesbarOpplysninger.harPermittering() = erSann(Permittering.oppfyllerKravetTilPermittering)

private fun LesbarOpplysninger.harPermitteringFiskeindustri() =
    erSann(PermitteringFraFiskeindustrien.oppfyllerKravetTilPermitteringFiskeindustri)

private fun LesbarOpplysninger.harLønnsgaranti() = erSann(Rettighetstype.lønnsgaranti)

private val grunnlagsdefinisjoner =
    listOf(
        Grunnlagsdefinisjon(
            DagpengerRettighetsgrunnlag.Ordinær,
            listOf(
                minsteinntekt,
                oppfyllerKravetTilVerneplikt,
                skalBrukeVerneplikt,
                Permittering.oppfyllerKravetTilPermittering,
                PermitteringFraFiskeindustrien.oppfyllerKravetTilPermitteringFiskeindustri,
                Rettighetstype.lønnsgaranti,
            ),
        ) {
            it.erSann(minsteinntekt) &&
                !it.brukerVerneplikt() &&
                !it.harPermittering() &&
                !it.harPermitteringFiskeindustri() &&
                !it.harLønnsgaranti()
        },
        Grunnlagsdefinisjon(
            DagpengerRettighetsgrunnlag.Verneplikt,
            listOf(oppfyllerKravetTilVerneplikt, skalBrukeVerneplikt),
        ) { it.brukerVerneplikt() },
        Grunnlagsdefinisjon(
            DagpengerRettighetsgrunnlag.Permittering,
            listOf(Permittering.oppfyllerKravetTilPermittering),
        ) { it.harPermittering() },
        Grunnlagsdefinisjon(
            DagpengerRettighetsgrunnlag.PermitteringFiskeindustri,
            listOf(PermitteringFraFiskeindustrien.oppfyllerKravetTilPermitteringFiskeindustri),
        ) { it.harPermitteringFiskeindustri() },
        Grunnlagsdefinisjon(
            DagpengerRettighetsgrunnlag.Lønnsgaranti,
            listOf(Rettighetstype.lønnsgaranti),
        ) { it.harLønnsgaranti() },
        Grunnlagsdefinisjon(
            DagpengerRettighetsgrunnlag.Etablering,
            listOf(Etablering.etableringGodkjent),
        ) { it.erSann(Etablering.etableringGodkjent) },
        Grunnlagsdefinisjon(
            DagpengerRettighetsgrunnlag.Utdanning,
            listOf(Utdanning.tarUtdanning, Utdanning.godkjentUnntakForUtdanning),
        ) { it.erSann(Utdanning.tarUtdanning) && it.erSann(Utdanning.godkjentUnntakForUtdanning) },
        Grunnlagsdefinisjon(
            DagpengerRettighetsgrunnlag.Eksport,
            listOf(Eksport.oppfyllerVilkårForEksport),
        ) { it.erSann(Eksport.oppfyllerVilkårForEksport) },
    )

/**
 * Hvert grunnlag får egne perioder, utledet fra gyldighetsperiodene til opplysningene det bygger på.
 * Vi vurderer grunnlagene mellom hvert tidspunkt der noen av opplysningene endrer seg, og slår sammen
 * sammenhengende perioder. Grunnlag gjelder bare mens brukeren har løpende rett.
 */
internal fun dagpengerRettighetsgrunnlag(opplysninger: LesbarOpplysninger): List<Rettighetsgrunnlagperiode> {
    val egne = opplysninger.somListe(Egne)
    val relevanteTyper = (grunnlagsdefinisjoner.flatMap { it.avhengerAv } + KravPåDagpenger.harLøpendeRett).distinct()
    val relevanteOpplysninger = relevanteTyper.flatMap { opplysninger.finnAlle(it) }

    val startpunkter =
        (
            listOf(LocalDate.MIN) +
                relevanteOpplysninger.flatMap {
                    listOf(it.gyldighetsperiode.fraOgMed, it.gyldighetsperiode.tilOgMed.dagenEtter())
                }
        ).filterNot { it == LocalDate.MAX }.toSortedSet().toList()

    return startpunkter
        .flatMapIndexed { index, fraOgMed ->
            val tilOgMed = startpunkter.getOrNull(index + 1)?.minusDays(1) ?: LocalDate.MAX
            val perioden = opplysninger.forDato(fraOgMed)
            val endret = relevanteOpplysninger.any { it in egne && it.gyldighetsperiode.overlapper(Gyldighetsperiode(fraOgMed, tilOgMed)) }
            val gjelder =
                when {
                    perioden.erSann(KravPåDagpenger.harLøpendeRett) -> grunnlagsdefinisjoner.filter { it.gjelder(perioden) }
                    else -> emptyList()
                }
            gjelder.map { Rettighetsgrunnlagperiode(it.grunnlag, fraOgMed, tilOgMed, endret) }
        }.groupBy { it.grunnlag }
        .flatMap { (_, perioder) -> perioder.slåSammenSammenhengende() }
        .sortedWith(compareBy({ it.fraOgMed }, { it.grunnlag.navn }))
}

private fun LocalDate.dagenEtter() = if (this == LocalDate.MAX) this else plusDays(1)

private fun List<Rettighetsgrunnlagperiode>.slåSammenSammenhengende(): List<Rettighetsgrunnlagperiode> =
    fold(emptyList()) { slått, periode ->
        val forrige = slått.lastOrNull()
        when {
            forrige != null && forrige.tilOgMed != LocalDate.MAX && forrige.tilOgMed.plusDays(1) == periode.fraOgMed ->
                slått.dropLast(1) + forrige.copy(tilOgMed = periode.tilOgMed, endret = forrige.endret || periode.endret)

            else -> slått + periode
        }
    }
