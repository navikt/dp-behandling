package no.nav.dagpenger.regel.prosess

import io.github.oshai.kotlinlogging.KotlinLogging
import io.opentelemetry.instrumentation.annotations.WithSpan
import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.PeriodisertVerdi
import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.opplysning.Regelverk
import no.nav.dagpenger.opplysning.TidslinjeBygger
import no.nav.dagpenger.opplysning.Utledning
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt
import java.time.LocalDate

fun interface PeriodeOverskrivingsStrategi {
    fun skalIkkeLeggesTil(
        eksisterende: List<Opplysning<Boolean>>,
        gyldighetsperiode: Gyldighetsperiode,
        periode: PeriodisertVerdi<Boolean>,
        kandidater: List<PeriodisertVerdi<Boolean>>,
    ): Boolean

    companion object {
        val BEHOLD_EKSISTERENDE =
            PeriodeOverskrivingsStrategi { eksisterende, gyldighetsperiode, periode, kandidater ->
                // En eksisterende periode som varer lenger enn kandidaten kan bare beholdes når en tilstøtende
                // kandidat tar over resten. Ellers er resten uavklart, og da skal ikke gammel rett bli stående.
                val etterfølges =
                    gyldighetsperiode.tilOgMed != LocalDate.MAX &&
                        kandidater.any { it.fraOgMed == gyldighetsperiode.tilOgMed.plusDays(1) }
                eksisterende.any {
                    it.verdi == periode.verdi &&
                        it.gyldighetsperiode.fraOgMed == gyldighetsperiode.fraOgMed &&
                        (
                            it.gyldighetsperiode.tilOgMed == gyldighetsperiode.tilOgMed ||
                                (it.gyldighetsperiode.tilOgMed > gyldighetsperiode.tilOgMed && etterfølges)
                        )
                }
            }
        val OVERSKRIV_ALLTID = PeriodeOverskrivingsStrategi { _, _, _, _ -> false }
    }
}

class RettighetsperiodePlugin(
    private val regelverk: Regelverk,
    private val overskrivingsStrategi: PeriodeOverskrivingsStrategi = PeriodeOverskrivingsStrategi.BEHOLD_EKSISTERENDE,
    private val slåSammenLike: Boolean = true,
) : ProsessPlugin {
    @WithSpan("RettighetsperiodePlugin.regelkjøringFerdig")
    override fun regelkjøringFerdig(kontekst: Prosesskontekst) {
        kontekst.kontekst(this)
        val opplysninger = kontekst.opplysninger
        val egne = opplysninger.kunEgne

        if (harSaksbehandlerKilde(egne)) return

        val krav = Kravtidslinje.fra(regelverk, opplysninger)
        val utfall = finnVurdertUtfall(opplysninger, krav.vilkår)

        fjernEgneRettighetsperioder(opplysninger, egne)

        val eksisterende = opplysninger.finnAlle(KravPåDagpenger.harLøpendeRett)
        val kandidatperioder =
            TidslinjeBygger(utfall).lagPeriode(slåSammenLike, krav.perioder) { kravPåDato, påDato ->
                kravPåDato?.erOppfylt(påDato)
            }

        RettighetsperiodeUtleder
            .utledNyeRettighetsperioder(eksisterende, kandidatperioder, overskrivingsStrategi)
            .forEach { nyPeriode ->
                loggVilkårsvurdering(nyPeriode, krav, utfall, kontekst)
                loggNyPeriode(nyPeriode, kontekst)
                opplysninger.leggTil(
                    Faktum(
                        KravPåDagpenger.harLøpendeRett,
                        nyPeriode.verdi,
                        nyPeriode.gyldighetsperiode,
                        Utledning(this.javaClass.simpleName, utfall),
                    ),
                )
            }
    }

    // Automatikken skal aldri overstyre en periode som er satt av noe annet enn seg selv (kilde != null).
    // I dag er `harLøpendeRett` fjernet fra saksbehandlers redigerbare opplysninger (se
    // BehandlingApiMapper.redigerbareOpplysninger), og ingen hendelse setter den direkte heller
    // - så sjekken slår aldri til i praksis. Den beholdes som et sikkerhetsnett: om redigeringstilgangen
    // gjeninnføres, eller en fremtidig hendelse setter perioden direkte, skal den fortsatt vinne over
    // automatikken.
    private fun harSaksbehandlerKilde(egne: LesbarOpplysninger): Boolean {
        val harPerioder = egne.har(KravPåDagpenger.harLøpendeRett)
        return harPerioder && egne.finnOpplysning(KravPåDagpenger.harLøpendeRett).kilde != null
    }

    private fun finnVurdertUtfall(
        opplysninger: LesbarOpplysninger,
        vilkår: Set<Opplysningstype<Boolean>>,
    ): List<Opplysning<Boolean>> {
        val prøvingsdato = opplysninger.finnNullableOpplysning(Søknadstidspunkt.prøvingsdato)?.verdi
        return opplysninger
            .somListe()
            .filter { it.opplysningstype in vilkår }
            .filter { prøvingsdato == null || !it.gyldighetsperiode.tilOgMed.isBefore(prøvingsdato) }
            .filterIsInstance<Opplysning<Boolean>>()
    }

    // Vi bygger hele tidslinja av rettighetsperioder på nytt for hver regelkjøring, så gamle egne
    // perioder må fjernes først - ellers vil de henge igjen som duplikater ved siden av de nye.
    private fun fjernEgneRettighetsperioder(
        opplysninger: Opplysninger,
        egne: LesbarOpplysninger,
    ) {
        egne.finnAlle(KravPåDagpenger.harLøpendeRett).forEach {
            opplysninger.fjern(it.id)
        }
    }

    override fun toSpesifikkKontekst() =
        SpesifikkKontekst(
            "RettighetsperiodePlugin",
        )

    private fun loggNyPeriode(
        nyPeriode: NyRettighetsperiode,
        kontekst: Prosesskontekst,
    ) {
        val melding = "Rettighetsperiode: legger til harLøpendeRett=${nyPeriode.verdi} for ${nyPeriode.gyldighetsperiode}"
        kontekst.info(melding)
        logger.info { melding }
    }

    // Loggen skal forklare perioden, så vi viser kravene og utfallene som gjaldt da perioden begynte
    private fun loggVilkårsvurdering(
        nyPeriode: NyRettighetsperiode,
        krav: Kravtidslinje,
        alleUtfall: List<Opplysning<Boolean>>,
        kontekst: Prosesskontekst,
    ) {
        val startdato = nyPeriode.gyldighetsperiode.fraOgMed
        val vilkår = krav.kravPå(startdato)?.vilkår ?: emptySet()
        val utfall = alleUtfall.filter { it.gyldighetsperiode.inneholder(startdato) }
        val vurderte = utfall.filter { it.opplysningstype in vilkår }.associateBy { it.opplysningstype }
        val alleOppfylt = vurderte.size == vilkår.size && vurderte.values.all { it.verdi }
        val antallOppfylt = vurderte.values.count { it.verdi }
        val antallIkkeOppfylt = vurderte.values.count { !it.verdi }
        val antallMangler = vilkår.size - vurderte.size

        val oppsummering =
            buildString {
                append("Rettighetsperiode: ${vilkår.size} vilkår vurdert")
                if (alleOppfylt) {
                    append(", alle oppfylt")
                } else {
                    if (antallOppfylt > 0) append(", $antallOppfylt oppfylt")
                    if (antallIkkeOppfylt > 0) {
                        append(
                            ", $antallIkkeOppfylt ikke oppfylt. Vilkår som ikke er oppfyllt(${
                                vurderte.filter { !it.value.verdi }.keys.joinToString(
                                    ", ",
                                )
                            }).",
                        )
                    }
                    if (antallMangler > 0) append(", $antallMangler mangler vurdering")
                }
            }
        kontekst.info(oppsummering)

        vilkår.forEach { vilkårType ->
            val vurdering = vurderte[vilkårType]
            val linje =
                when {
                    vurdering == null -> "⊘ $vilkårType (mangler vurdering)"
                    vurdering.verdi -> "✓ $vilkårType (${vurdering.gyldighetsperiode})"
                    else -> "✗ $vilkårType (${vurdering.gyldighetsperiode})"
                }
            kontekst.info(linje)
        }

        logger.info { oppsummering }
    }

    companion object {
        private val logger = KotlinLogging.logger {}
    }
}
