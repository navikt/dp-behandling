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
        registrer(MeldekortBeregningPlugin(regelverk.kvoter()))
        // Må kjøre etter beregningen: kvotetellingen skriver opplysninger som ugyldiggjør allerede utledede rettighetsperioder
        registrer(RettighetsperiodePlugin(regelverk))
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

        val førsteMeldedagMedRett =
            maxOf(
                rettighetsperioder.firstOrNull { it.overlapper(meldeperiode) }?.fraOgMed ?: meldeperiode.fraOgMed,
                meldeperiode.fraOgMed,
            )

        logger.info {
            "Meldeperiode: $meldeperiode, førsteMeldedagMedRett: $førsteMeldedagMedRett, tilOgMed: ${meldeperiode.tilOgMed}, innvilgelsesdato: $regelverksdato"
        }

        return Regelkjøring(
            regelverksdato = regelverksdato,
            prøvingsperiode = Prøvingsperiode(start = førsteMeldedagMedRett, endInclusive = meldeperiode.tilOgMed),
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
