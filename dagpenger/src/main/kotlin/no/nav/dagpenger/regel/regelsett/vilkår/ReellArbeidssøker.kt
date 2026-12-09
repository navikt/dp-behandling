package no.nav.dagpenger.regel.regelsett.vilkår

import no.nav.dagpenger.avklaring.Kontrollpunkt
import no.nav.dagpenger.opplysning.Opplysningsformål.Bruker
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.aldriSynlig
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.boolsk
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.desimaltall
import no.nav.dagpenger.opplysning.OverlappStrategi
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.alle
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.innhentMed
import no.nav.dagpenger.opplysning.regel.somUtgangspunkt
import no.nav.dagpenger.opplysning.regel.størreEnnEllerLik
import no.nav.dagpenger.opplysning.verdier.enhet.Enhet
import no.nav.dagpenger.regel.Avklaringspunkter.IkkeRegistrertSomArbeidsøker
import no.nav.dagpenger.regel.Avklaringspunkter.ReellArbeidssøkerUnntak
import no.nav.dagpenger.regel.Behov.HelseTilAlleTyperJobb
import no.nav.dagpenger.regel.Behov.KanJobbeDeltid
import no.nav.dagpenger.regel.Behov.KanJobbeHvorSomHelst
import no.nav.dagpenger.regel.Behov.VilligTilÅBytteYrke
import no.nav.dagpenger.regel.Behov.ØnsketArbeidstid
import no.nav.dagpenger.regel.OpplysningsTyper.ErArbeidsførId
import no.nav.dagpenger.regel.OpplysningsTyper.GodkjentArbeidsuførId
import no.nav.dagpenger.regel.OpplysningsTyper.GodkjentDeltidssøkerId
import no.nav.dagpenger.regel.OpplysningsTyper.GodkjentLokalArbeidssøker
import no.nav.dagpenger.regel.OpplysningsTyper.KanJobbeDeltidId
import no.nav.dagpenger.regel.OpplysningsTyper.KanJobbeHvorSomHelstId
import no.nav.dagpenger.regel.OpplysningsTyper.KravTilArbeidssøkerId
import no.nav.dagpenger.regel.OpplysningsTyper.OppfyllerKravTilArbeidsførId
import no.nav.dagpenger.regel.OpplysningsTyper.OppfyllerKravTilArbeidssøkerId
import no.nav.dagpenger.regel.OpplysningsTyper.OppfyllerKravTilMobilitetId
import no.nav.dagpenger.regel.OpplysningsTyper.OppfyllerKravetTilEthvertArbeidId
import no.nav.dagpenger.regel.OpplysningsTyper.VilligTilEthvertArbeidId
import no.nav.dagpenger.regel.OpplysningsTyper.minimumVanligArbeidstidId
import no.nav.dagpenger.regel.OpplysningsTyper.villigTilMinimumArbeidstidId
import no.nav.dagpenger.regel.OpplysningsTyper.ønsketArbeidstidId
import no.nav.dagpenger.regel.oppfyllerKravetTilMinsteinntektEllerVerneplikt
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.uføre
import no.nav.dagpenger.regel.regelsett.vilkår.Alderskrav.kravTilAlder
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalReellArbeidssøkerVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype

object ReellArbeidssøker {
    // c.	å ta arbeid uavhengig av om det er på heltid eller deltid,
    val kanJobbeDeltid =
        boolsk(
            KanJobbeDeltidId,
            beskrivelse = "Kan jobbe heltid og deltid",
            Bruker,
            behovId = KanJobbeDeltid,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val godkjentDeltidssøker =
        boolsk(GodkjentDeltidssøkerId, "Det er godkjent at bruker kun søker deltidsarbeid", synlig = {
            it.har(kanJobbeDeltid) && it.finnAlle(kanJobbeDeltid).any { it.verdi == false }
        }, overlappStrategi = OverlappStrategi.BEVAR_HØYRE)

    val oppfyllerKravTilArbeidssøker =
        boolsk(OppfyllerKravTilArbeidssøkerId, "Oppfyller kravet til heltid- og deltidsarbeid", synlig = aldriSynlig)

    // b.	å ta arbeid hvor som helst i Norge,
    val kanJobbeHvorSomHelst =
        boolsk(
            KanJobbeHvorSomHelstId,
            beskrivelse = "Kan jobbe i hele Norge",
            Bruker,
            behovId = KanJobbeHvorSomHelst,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val godkjentLokalArbeidssøker =
        boolsk(GodkjentLokalArbeidssøker, "Det er godkjent at bruker kun søker arbeid lokalt", synlig = {
            it.erSann(kanJobbeHvorSomHelst) == false
        }, overlappStrategi = OverlappStrategi.BEVAR_HØYRE)

    val oppfyllerKravTilMobilitet = boolsk(OppfyllerKravTilMobilitetId, "Oppfyller kravet til mobilitet", synlig = aldriSynlig)

    //  Som reell arbeidssøker regnes den som er arbeidsfør,
    val erArbeidsfør =
        boolsk(
            ErArbeidsførId,
            beskrivelse = "Kan ta alle typer arbeid",
            Bruker,
            behovId = HelseTilAlleTyperJobb,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val godkjentArbeidsufør =
        boolsk(GodkjentArbeidsuførId, "Har helsemessige begrensninger og kan ikke ta alle typer arbeid", synlig = {
            it.erSann(erArbeidsfør) == false
        }, overlappStrategi = OverlappStrategi.BEVAR_HØYRE)
    val oppfyllerKravTilArbeidsfør = boolsk(OppfyllerKravTilArbeidsførId, "Oppfyller kravet til å være arbeidsfør", synlig = aldriSynlig)

    // a.	å ta ethvert arbeid som er lønnet etter tariff eller sedvane,
    val villigTilEthvertArbeid =
        boolsk(
            VilligTilEthvertArbeidId,
            beskrivelse = "Villig til å bytte yrke",
            Bruker,
            behovId = VilligTilÅBytteYrke,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val oppfyllerKravetTilEthvertArbeid =
        boolsk(OppfyllerKravetTilEthvertArbeidId, "Oppfyller kravet til å ta ethvert arbeid", synlig = aldriSynlig)

    val kravTilArbeidssøker = boolsk(KravTilArbeidssøkerId, "Reell arbeidssøker")

    val ønsketArbeidstid =
        desimaltall(
            ønsketArbeidstidId,
            "Ønsket arbeidstid",
            Bruker,
            behovId = ØnsketArbeidstid,
            synlig = { it.erSann(kanJobbeDeltid) == false },
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val minimumVanligArbeidstid =
        desimaltall(minimumVanligArbeidstidId, "Minimum vanlig arbeidstid", synlig = { it.erSann(uføre) }, enhet = Enhet.Timer)
    private val villigTilMinimumArbeidstid =
        boolsk(
            villigTilMinimumArbeidstidId,
            "Villig til å jobbe minimum arbeidstid",
            synlig = { it.erSann(kanJobbeDeltid) == false },
            enhet = Enhet.Timer,
        )

    val regelsett =
        vilkår(folketrygden.hjemmel(4, 5, "Reelle arbeidssøkere", "Reell arbeidssøker")) {
            forutsetter(Alderskrav.regelsett)
            aktivNår(skalReellArbeidssøkerVurderes)

            regel(ønsketArbeidstid) { innhentMed(søknadIdOpplysningstype) }
            regel(minimumVanligArbeidstid) { somUtgangspunkt(18.75, søknadIdOpplysningstype) }
            regel(villigTilMinimumArbeidstid) { størreEnnEllerLik(ønsketArbeidstid, minimumVanligArbeidstid) }

            // Betingelser
            regel(kanJobbeDeltid) { innhentMed(søknadIdOpplysningstype) }
            regel(kanJobbeHvorSomHelst) { innhentMed(søknadIdOpplysningstype) }
            regel(erArbeidsfør) { innhentMed(søknadIdOpplysningstype) }
            regel(villigTilEthvertArbeid) { innhentMed(søknadIdOpplysningstype) }

            // Unntak
            regel(godkjentDeltidssøker) { somUtgangspunkt(false, kanJobbeDeltid) }
            regel(godkjentLokalArbeidssøker) { somUtgangspunkt(false, kanJobbeHvorSomHelst) }
            regel(godkjentArbeidsufør) { somUtgangspunkt(false, erArbeidsfør) }

            betingelse(oppfyllerKravTilArbeidssøker) { enAv(kanJobbeDeltid, godkjentDeltidssøker) }
            betingelse(oppfyllerKravTilMobilitet) { enAv(kanJobbeHvorSomHelst, godkjentLokalArbeidssøker) }
            betingelse(oppfyllerKravTilArbeidsfør) { enAv(erArbeidsfør, godkjentArbeidsufør) }
            betingelse(oppfyllerKravetTilEthvertArbeid) { enAv(villigTilEthvertArbeid) }

            utfall(kravTilArbeidssøker) {
                alle(
                    villigTilMinimumArbeidstid,
                    oppfyllerKravTilArbeidssøker,
                    oppfyllerKravTilMobilitet,
                    oppfyllerKravTilArbeidsfør,
                    oppfyllerKravetTilEthvertArbeid,
                )
            }

            ønsketResultat(skalReellArbeidssøkerVurderes)

            avklaring(ReellArbeidssøkerUnntak)
            avklaring(IkkeRegistrertSomArbeidsøker)

            påvirkerResultat {
                if (!it.erSann(skalReellArbeidssøkerVurderes) && !oppfyllerKravetTilMinsteinntektEllerVerneplikt(it)) {
                    return@påvirkerResultat false
                }
                it.erSann(kravTilAlder) || oppfyllerKravetTilMinsteinntektEllerVerneplikt(it)
            }
        }

    val ReellArbeidssøkerKontroll =
        Kontrollpunkt(ReellArbeidssøkerUnntak) {
            if (it.har(skalReellArbeidssøkerVurderes) && !it.erSann(skalReellArbeidssøkerVurderes)) {
                return@Kontrollpunkt false
            }
            if (it.erSann(godkjentDeltidssøker) ||
                it.erSann(godkjentLokalArbeidssøker) ||
                it.erSann(godkjentArbeidsufør)
            ) {
                // Om det er gitt unntak så trengs ikke avklaringen
                return@Kontrollpunkt false
            }

            (it.har(kanJobbeDeltid) && it.finnOpplysning(kanJobbeDeltid).verdi == false) ||
                (it.har(kanJobbeHvorSomHelst) && it.finnOpplysning(kanJobbeHvorSomHelst).verdi == false) ||
                (it.har(erArbeidsfør) && it.finnOpplysning(erArbeidsfør).verdi == false) ||
                (it.har(villigTilEthvertArbeid) && it.finnOpplysning(villigTilEthvertArbeid).verdi == false)
        }
}
