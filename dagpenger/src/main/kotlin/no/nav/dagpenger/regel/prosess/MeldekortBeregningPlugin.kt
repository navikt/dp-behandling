package no.nav.dagpenger.regel.prosess

import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.KvoteDefinisjon
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.medSpan
import no.nav.dagpenger.opplysning.verdier.Periode
import no.nav.dagpenger.regel.KvotetellingsSkriver
import no.nav.dagpenger.regel.regelsett.beregning.Arbeidsdag
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.beregning.Beregning.erSanksjonsdag
import no.nav.dagpenger.regel.regelsett.beregning.Beregning.forbruk
import no.nav.dagpenger.regel.regelsett.beregning.Beregning.oppfyllerKravTilTaptArbeidstidIPerioden
import no.nav.dagpenger.regel.regelsett.beregning.Beregning.utbetaling
import no.nav.dagpenger.regel.regelsett.beregning.Beregning.utbetalingForPeriode
import no.nav.dagpenger.regel.regelsett.beregning.Beregningresultat
import no.nav.dagpenger.regel.regelsett.beregning.Beregningresultat.Beregningsdag.Forbruksdag
import no.nav.dagpenger.regel.regelsett.beregning.BeregningsperiodeFabrikk
import no.nav.dagpenger.regel.regelsett.beregning.IkkeRettighetDag
import no.nav.dagpenger.regel.regelsett.beregning.TerskelTrekkForSenMelding
import no.nav.dagpenger.regel.regelsett.fastsetting.PermitteringFastsetting
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger.harLøpendeRett
import no.nav.dagpenger.regel.regelsett.vilkår.Permittering
import no.nav.dagpenger.regel.regelsett.vilkår.TreMeldePerioderUtentilstrekkeligTapAvArbeidstid.trePåfølgendePerioderUtenTilstrekkeligTap

class MeldekortBeregningPlugin(
    private val kvoter: List<KvoteDefinisjon>,
) : ProsessPlugin {
    override fun regelkjøringFerdig(kontekst: Prosesskontekst) {
        val opplysninger = kontekst.opplysninger
        val meldeperiode = meldeperiode(opplysninger)
        beregnForPeriode(kontekst, meldeperiode)
    }

    fun beregnForPeriode(
        kontekst: Prosesskontekst,
        meldeperiode: Periode,
    ): Beregningresultat =
        telemetri.medSpan(
            "MeldekortBeregningPlugin.beregnForPeriode",
            mapOf("fraOgMed" to meldeperiode.fraOgMed.toString(), "tilOgMed" to meldeperiode.tilOgMed.toString()),
        ) {
            beregnForPeriodeIntern(kontekst, meldeperiode)
        }

    private fun beregnForPeriodeIntern(
        kontekst: Prosesskontekst,
        meldeperiode: Periode,
    ): Beregningresultat {
        kontekst.kontekst(this)
        val opplysninger = kontekst.opplysninger
        val gyldighetsperiode = Gyldighetsperiode(meldeperiode.fraOgMed, meldeperiode.tilOgMed)
        kontekst.info("Beregner meldeperiode: ${gyldighetsperiode.fraOgMed} til ${gyldighetsperiode.tilOgMed}")

        opplysninger.fastsettMeldtITide(meldeperiode, gyldighetsperiode)

        val resultat =
            BeregningsperiodeFabrikk(meldeperiode.fraOgMed, meldeperiode.tilOgMed, opplysninger, kvoter)
                .lagBeregningsperiode()
                .resultat

        opplysninger.lagreEgenandel(resultat, gyldighetsperiode)
        opplysninger.lagreBeregningsverdier(resultat, gyldighetsperiode)

        opplysninger.leggTil(Faktum(utbetalingForPeriode, resultat.utbetaling, gyldighetsperiode))
        if (!opplysninger.erStanset(meldeperiode)) {
            opplysninger.leggTil(
                Faktum(oppfyllerKravTilTaptArbeidstidIPerioden, resultat.oppfyllerKravTilTaptArbeidstid, gyldighetsperiode),
            )
        }

        val forbruksdager = resultat.beregningsdager
        forbruksdager
            .forEach { dag ->
                val dagGyldighetsperiode = dag.gyldighetsperiode
                opplysninger.leggTil(Faktum(forbruk, dag is Forbruksdag, dagGyldighetsperiode))
                opplysninger.leggTil(Faktum(utbetaling, dag.tilUtbetaling, dagGyldighetsperiode))
                opplysninger.leggTil(Faktum(erSanksjonsdag, dag.avviklerSanksjon, dagGyldighetsperiode))
            }

        opplysninger.tellPermitteringsdager(forbruksdager)

        Kvoteteller(kvoter, resultat.beregningsdager)
            .beregn(opplysninger, meldeperiode.fraOgMed)
            .forEach { (kvote, kvoteresultat) -> KvotetellingsSkriver(kvote).skriv(kontekst, kvoteresultat) }
        return resultat
    }

    // En stanset periode har ingen arbeidsdager å beregne, og ville overskrevet grunnlaget for stansen med «oppfylt»
    private fun Opplysninger.erStanset(meldeperiode: Periode) =
        forDato(meldeperiode.fraOgMed).finnNullableOpplysning(trePåfølgendePerioderUtenTilstrekkeligTap)?.verdi == false

    private fun Opplysninger.tellPermitteringsdager(meldeperiode: List<Beregningresultat.Beregningsdag>) {
        if (mangler(Permittering.oppfyllerKravetTilPermittering)) return
        val permitteringsperioder = finnAlle(Permittering.oppfyllerKravetTilPermittering).filter { it.verdi }.map { it.gyldighetsperiode }

        val overstyrteDager =
            finnAlle(PermitteringFastsetting.permitteringsdag)
                .filter { it.kilde is Saksbehandlerkilde }
                .map { it.gyldighetsperiode }

        meldeperiode
            .filterNot { beregningsdag -> overstyrteDager.any { it.inneholder(beregningsdag.dag.dato) } }
            .forEach { beregningsdag ->
                val erPermittert = permitteringsperioder.any { it.inneholder(beregningsdag.dag.dato) }
                val erArbeidsdag = beregningsdag.dag is Arbeidsdag
                val erDagUtenRett = beregningsdag.dag is IkkeRettighetDag
                val erPermitteringsdag = erPermittert && (erArbeidsdag || erDagUtenRett)

                leggTil(Faktum(PermitteringFastsetting.permitteringsdag, erPermitteringsdag, Gyldighetsperiode.kun(beregningsdag.dag.dato)))
            }
    }

    private fun Opplysninger.lagreEgenandel(
        resultat: Beregningresultat,
        gyldighetsperiode: Gyldighetsperiode,
    ) {
        leggTil(Faktum(Beregning.forbruktEgenandel, resultat.forbruktEgenandel, gyldighetsperiode))
        leggTil(Faktum(Beregning.gjenståendeEgenandel, resultat.gjenståendeEgenandel, gyldighetsperiode))
    }

    private fun Opplysninger.lagreBeregningsverdier(
        resultat: Beregningresultat,
        gyldighetsperiode: Gyldighetsperiode,
    ) {
        leggTil(Faktum(Beregning.sumFva, resultat.sumFva.timer, gyldighetsperiode))
        leggTil(Faktum(Beregning.sumArbeidstimer, resultat.sumArbeidstimer.timer, gyldighetsperiode))
        leggTil(Faktum(Beregning.prosentfaktor, resultat.prosentfaktor, gyldighetsperiode))
    }

    private fun Opplysninger.fastsettMeldtITide(
        meldeperiode: Periode,
        gyldighetsperiode: Gyldighetsperiode,
    ) {
        val innvilgelseDatoer = finnAlle(harLøpendeRett).filter { it.verdi }.map { it.gyldighetsperiode.fraOgMed }
        if (innvilgelseDatoer.any { gyldighetsperiode.inneholder(it) }) {
            leggTil(Faktum(Beregning.meldtITide, true, gyldighetsperiode))
            return
        }

        val terskelForAntallDagerEnIkkeKanVæreMeldt = TerskelTrekkForSenMelding.forDato(meldeperiode.fraOgMed)
        val antallIkkeMeldtDager =
            finnAlle(Beregning.meldt)
                .filter { it.gyldighetsperiode.overlapper(gyldighetsperiode) }
                .filterNot { it.verdi }
                .size
        val erMeldtITide = antallIkkeMeldtDager < terskelForAntallDagerEnIkkeKanVæreMeldt

        leggTil(Faktum(Beregning.meldtITide, erMeldtITide, gyldighetsperiode))
    }

    private fun meldeperiode(opplysninger: Opplysninger): Periode = opplysninger.kunEgne.finnOpplysning(Beregning.meldeperiode).verdi

    override fun toSpesifikkKontekst() =
        SpesifikkKontekst(
            "MeldekortBeregningPlugin",
        )
}
