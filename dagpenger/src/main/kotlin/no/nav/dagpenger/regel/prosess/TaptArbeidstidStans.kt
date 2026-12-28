package no.nav.dagpenger.regel.prosess
import no.nav.dagpenger.aktivitetslogg.SpesifikkKontekst
import no.nav.dagpenger.opplysning.Faktum
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysning
import no.nav.dagpenger.opplysning.ProsessPlugin
import no.nav.dagpenger.opplysning.Prosesskontekst
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.vilkår.Gjenopptak
import no.nav.dagpenger.regel.regelsett.vilkår.TreMeldePerioderUtentilstrekkeligTapAvArbeidstid.trePåfølgendePerioderUtenTilstrekkeligTap
import java.time.LocalDate

/**
 * Stans av dagpenger ved manglende tapt arbeidstid over flere meldeperioder.
 *
 * Dersom bruker ikke oppfyller kravet til tapt arbeidstid i [Beregning.maksAntallPerioderMedIkkeTaptArbeidstid]
 * påfølgende meldeperioder, oppfylles ikke lenger vilkåret om tap av arbeidstid (§ 4-3),
 * og dagpengene stanses fra og med den første meldeperioden som ikke oppfylte kravet.
 */
class TaptArbeidstidStans : ProsessPlugin {
    override fun regelkjøringFerdig(kontekst: Prosesskontekst) {
        kontekst.kontekst(this)
        val opplysninger = kontekst.opplysninger

        val sisteGjenopptak = opplysninger.sisteGjenopptak()
        val påfølgendeUtenTapt =
            opplysninger
                .finnAlle(Beregning.oppfyllerKravTilTaptArbeidstidIPerioden)
                .sortedBy { it.gyldighetsperiode.fraOgMed }
                .filter { it.tilhører(sisteGjenopptak) }
                .takeLastWhile { !it.verdi }

        val maksAntallPerioder = opplysninger.finnOpplysning(Beregning.maksAntallPerioderMedIkkeTaptArbeidstid)
        if (påfølgendeUtenTapt.size >= maksAntallPerioder.verdi) {
            val stansFraOgMed = påfølgendeUtenTapt.first().gyldighetsperiode.fraOgMed
            val stansperiode = Gyldighetsperiode(stansFraOgMed)
            val stansedePerioder =
                opplysninger
                    .finnAlle(trePåfølgendePerioderUtenTilstrekkeligTap)
                    .filter { !it.verdi }
                    .map { it.gyldighetsperiode }
            if (stansperiode.minus(stansedePerioder).isEmpty()) return

            kontekst.info(
                "Bruker har ikke oppfylt kravet til tapt arbeidstid i ${påfølgendeUtenTapt.size} påfølgende perioder. Stans av dagpenger fra og med $stansFraOgMed.",
            )

            val utledetAv = opplysninger.finnOpplysning(trePåfølgendePerioderUtenTilstrekkeligTap).utledetAv
            opplysninger.leggTil(Faktum(trePåfølgendePerioderUtenTilstrekkeligTap, false, stansperiode, utledetAv))

            kontekst.beOmRekjøring(javaClass.simpleName)
        }
    }

    override fun toSpesifikkKontekst() = SpesifikkKontekst("TaptArbeidstidStans")
}

@JvmInline
private value class SisteGjenopptak(
    val fraOgMed: LocalDate?,
)

private fun LesbarOpplysninger.sisteGjenopptak() =
    SisteGjenopptak(
        finnAlle(Gjenopptak.skalGjenopptas)
            .filter { it.verdi }
            .maxOfOrNull { it.gyldighetsperiode.fraOgMed },
    )

// Perioder før et gjenopptak har allerede ført til stans, og teller ikke med i en ny telling
private fun Opplysning<*>.tilhører(gjenopptak: SisteGjenopptak) =
    gjenopptak.fraOgMed == null || gyldighetsperiode.tilOgMed >= gjenopptak.fraOgMed
