package no.nav.dagpenger.regel.beregning

import io.kotest.matchers.shouldBe
import no.nav.dagpenger.dato.juli
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Forbrukstype
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.KvoteDefinisjon
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Tildelingsgrunnlag
import no.nav.dagpenger.opplysning.tomHjemmel
import no.nav.dagpenger.opplysning.verdier.Beløp
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.beregning.BeregningsperiodeFabrikk
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengeperiode
import no.nav.dagpenger.regel.regelsett.fastsetting.Egenandel
import no.nav.dagpenger.regel.regelsett.fastsetting.TidsbegrensetBortfall
import no.nav.dagpenger.regel.regelsett.fastsetting.Vanligarbeidstid
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.TapAvArbeidsinntektOgArbeidstid
import org.junit.jupiter.api.Test

class BeregningsperiodeFabrikkSanksjonTest {
    private val bortfall =
        KvoteDefinisjon(
            hjemmel = tomHjemmel("Tidsbegrenset bortfall"),
            tildelingsgrunnlag = Tildelingsgrunnlag(TidsbegrensetBortfall.antallBortfallsdager),
            tellesNår = Beregning.erSanksjonsdag,
            forbruksteller = Beregning.forbruktBortfallsdager,
            gjenstående = Beregning.gjenståendeBortfallsdager,
            sisteForbruk = Beregning.sisteBortfallsdagMedForbruk,
            sisteGjenstående = Beregning.sisteGjenståendeBortfallsdager,
            forbrukstype = Forbrukstype.Sanksjon,
            utløsendeBetingelse = TidsbegrensetBortfall.harTidsbegrensetBortfall,
        )

    @Test
    fun `sanksjon som gjelder først midt i meldeperioden avvikles fra første dag med sanksjon`() {
        val meldeperiode = Gyldighetsperiode(7.juli(2025), 20.juli(2025))
        val opplysninger =
            Opplysninger().apply {
                leggTil(Faktum(Dagpengeperiode.antallStønadsdager, 260, meldeperiode))
                leggTil(Faktum(Egenandel.egenandel, Beløp(0), meldeperiode))
                leggTil(Faktum(KravPåDagpenger.harLøpendeRett, true, meldeperiode))
                leggTil(Faktum(Beregning.meldtITide, true, meldeperiode))
                leggTil(Faktum(Beregning.arbeidsdag, true, meldeperiode))
                leggTil(Faktum(Beregning.arbeidstimer, 0.0, meldeperiode))
                leggTil(Faktum(DagpengenesStørrelse.dagsatsEtterSamordningMedBarnetillegg, Beløp(1000), meldeperiode))
                leggTil(Faktum(Vanligarbeidstid.fastsattVanligArbeidstid, 37.5, meldeperiode))
                leggTil(Faktum(TapAvArbeidsinntektOgArbeidstid.kravTilArbeidstidsreduksjon, 50.0, meldeperiode))
                leggTil(Faktum(TidsbegrensetBortfall.antallBortfallsdager, 0, Gyldighetsperiode(1.juli(2025), 9.juli(2025))))
                leggTil(Faktum(TidsbegrensetBortfall.antallBortfallsdager, 3, Gyldighetsperiode(10.juli(2025))))
            }

        val resultat =
            BeregningsperiodeFabrikk(meldeperiode.fraOgMed, meldeperiode.tilOgMed, opplysninger, listOf(bortfall))
                .lagBeregningsperiode()
                .resultat

        resultat.forbruksdager.filter { it.avviklerSanksjon }.map { it.dag.dato } shouldBe
            listOf(10.juli(2025), 11.juli(2025), 14.juli(2025))
    }
}
