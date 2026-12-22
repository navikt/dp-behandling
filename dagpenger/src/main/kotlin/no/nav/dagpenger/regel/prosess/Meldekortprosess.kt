package no.nav.dagpenger.regel.prosess

import io.github.oshai.kotlinlogging.KotlinLogging
import no.nav.dagpenger.opplysning.Forretningsprosess
import no.nav.dagpenger.opplysning.Gyldighetsperiode
import no.nav.dagpenger.opplysning.IKontrollpunkt
import no.nav.dagpenger.opplysning.LesbarOpplysninger
import no.nav.dagpenger.opplysning.Opplysninger
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.regel.Ekstern
import no.nav.dagpenger.opplysning.regelkjøring.Prøvingsperiode
import no.nav.dagpenger.opplysning.regelkjøring.Regelkjøring
import no.nav.dagpenger.regel.RegelverkDagpenger
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.vilkår.Alderskrav
import no.nav.dagpenger.regel.regelsett.vilkår.KravPåDagpenger
import no.nav.dagpenger.regel.regelsett.vilkår.TreMeldePerioderUtentilstrekkeligTapAvArbeidstid
import java.time.LocalDate

class Meldekortprosess : Forretningsprosess(RegelverkDagpenger) {
    init {
        registrer(AlderskravPlugin())
        registrer(RettighetsperiodePlugin(regelverk))
        registrer(MeldekortBeregningPlugin(regelverk.kvoter()))
        registrer(TaptArbeidstidStans())
    }

    override fun regelkjøring(opplysninger: Opplysninger): Regelkjøring {
        val meldeperiode = meldeperiode(opplysninger)

        val løpendeRett = opplysninger.finnAlle(KravPåDagpenger.harLøpendeRett)
        logger.info {
            "Har '${KravPåDagpenger.harLøpendeRett.navn}' i ${løpendeRett.size} perioder: ${løpendeRett.joinToString {
                "${it.gyldighetsperiode}: ${it.verdi}"
            }}"
        }
        val rettighetsperioder = løpendeRett.filter { it.verdi }.map { it.gyldighetsperiode }
        val regelverksdato = rettighetsperioder.minOf { it.fraOgMed }
        val overlappendeRett = rettighetsperioder.filter { it.overlapper(meldeperiode) }

        val førsteMeldedagMedRett =
            maxOf(
                overlappendeRett.firstOrNull()?.fraOgMed ?: meldeperiode.fraOgMed,
                meldeperiode.fraOgMed,
            )
        // Retten kan ta slutt midt i meldeperioden. Da skal vi ikke vurdere dagene etter, for det kan åpne en avsluttet rett igjen.
        val sisteMeldedagMedRett =
            overlappendeRett.maxOfOrNull { it.tilOgMed }?.let { minOf(it, meldeperiode.tilOgMed) } ?: meldeperiode.tilOgMed

        logger.info {
            "Meldeperiode: $meldeperiode, førsteMeldedagMedRett: $førsteMeldedagMedRett, sisteMeldedagMedRett: $sisteMeldedagMedRett, innvilgelsesdato: $regelverksdato"
        }

        return Regelkjøring(
            regelverksdato = regelverksdato,
            prøvingsperiode = Prøvingsperiode(start = førsteMeldedagMedRett, endInclusive = sisteMeldedagMedRett),
            opplysninger = opplysninger,
            forretningsprosess = this,
        )
    }

    // Meldekort henter ikke på nytt det som allerede er innhentet, selv om prøvingsdato har flyttet seg
    override fun produsenter(
        regelverksdato: LocalDate,
        opplysningerPåPrøvingsdato: LesbarOpplysninger,
    ) = super.produsenter(regelverksdato, opplysningerPåPrøvingsdato).filterNot { (type, regel) ->
        regel is Ekstern<*> && opplysningerPåPrøvingsdato.har(type)
    }

    override fun kontrollpunkter(): List<IKontrollpunkt> =
        listOf(
            Alderskrav.StansAlderKontroll,
            TreMeldePerioderUtentilstrekkeligTapAvArbeidstid.OverTerskelKontroll,
        )

    override fun kreverTotrinnskontroll(opplysninger: LesbarOpplysninger) =
        opplysninger.kunEgne.somListe().any { it.kilde is Saksbehandlerkilde }

    override fun virkningsdato(opplysninger: LesbarOpplysninger): LocalDate = meldeperiode(opplysninger).tilOgMed

    private fun meldeperiode(opplysninger: LesbarOpplysninger): Gyldighetsperiode =
        opplysninger.kunEgne.finnOpplysning(Beregning.meldeperiode).gyldighetsperiode

    private companion object {
        private val logger = KotlinLogging.logger { }
    }
}
