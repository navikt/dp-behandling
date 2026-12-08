package no.nav.dagpenger.regel.regelsett.vilkår

import no.nav.dagpenger.avklaring.Kontrollpunkt
import no.nav.dagpenger.opplysning.Opplysningsformål
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.boolsk
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.erSann
import no.nav.dagpenger.opplysning.regel.innhentMed
import no.nav.dagpenger.regel.Avklaringspunkter
import no.nav.dagpenger.regel.Behov
import no.nav.dagpenger.regel.OpplysningsTyper.SkalBrukeVernepliktId
import no.nav.dagpenger.regel.OpplysningsTyper.avtjentVernepliktId
import no.nav.dagpenger.regel.OpplysningsTyper.oppfyllerKravetTilVernepliktId
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag.grunnlagForVernepliktErGunstigst
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt.minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Rettighetstype.skalVernepliktVurderes
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.søknadIdOpplysningstype

object Verneplikt {
    val avtjentVerneplikt =
        boolsk(
            avtjentVernepliktId,
            "Bruker har oppgitt verneplikt i søknaden",
            formål = Opplysningsformål.Bruker,
            behovId = Behov.Verneplikt,
        )
    val oppfyllerKravetTilVerneplikt = boolsk(oppfyllerKravetTilVernepliktId, "Oppfyller kravet til verneplikt")

    // Saksbehandler kan overstyre om fastsettelsene fra verneplikt eller de ordinære skal brukes
    val skalBrukeVerneplikt =
        boolsk(
            SkalBrukeVernepliktId,
            "Bruker har valgt vernepliktsregler fremfor ordinære dagpengeregler",
            synlig = { it.erSann(minsteinntekt) || it.erSann(skalVernepliktVurderes) },
        )

    val regelsett =
        vilkår(
            folketrygden.hjemmel(4, 19, "Dagpenger etter avtjent verneplikt", "Verneplikt"),
        ) {
            forutsetter(Alderskrav.regelsett)

            regel(avtjentVerneplikt) { innhentMed(søknadIdOpplysningstype) }

            // Verneplikt brukes som standard når grunnlaget er gunstigst, men saksbehandler kan overstyre
            regel(skalBrukeVerneplikt) { enAv(grunnlagForVernepliktErGunstigst) }

            utfall(oppfyllerKravetTilVerneplikt) { erSann(avtjentVerneplikt) }

            avklaring(Avklaringspunkter.Verneplikt)

            påvirkerResultat {
                val skalVurderes = it.erSann(skalVernepliktVurderes)
                val oppfyllerVerneplikt = it.erSann(oppfyllerKravetTilVerneplikt)
                val vernepliktErGunstigst = it.erSann(skalBrukeVerneplikt)
                val oppfyllerMinsteinntekt = it.erSann(minsteinntekt)
                val søktOmVerneplikt = it.erSann(avtjentVerneplikt)

                if (!skalVurderes) {
                    return@påvirkerResultat false
                }

                if (skalVurderes && (vernepliktErGunstigst || !oppfyllerMinsteinntekt)) {
                    return@påvirkerResultat true
                }

                if (søktOmVerneplikt && !oppfyllerVerneplikt && !vernepliktErGunstigst && !oppfyllerMinsteinntekt) {
                    return@påvirkerResultat true
                }

                return@påvirkerResultat false
            }
        }

    val VernepliktKontroll =
        Kontrollpunkt(avklaringkode = Avklaringspunkter.Verneplikt) { opplysninger ->
            opplysninger.har(avtjentVerneplikt) && opplysninger.finnOpplysning(avtjentVerneplikt).verdi
        }

    val BrukVernepliktKontroll =
        Kontrollpunkt(avklaringkode = Avklaringspunkter.VernepliktEllerOrdinær) { opplysninger ->
            opplysninger.erSann(minsteinntekt)
            opplysninger.erSann(skalVernepliktVurderes) &&
                opplysninger.erSann(oppfyllerKravetTilVerneplikt) &&
                opplysninger.har(skalBrukeVerneplikt) &&
                opplysninger.finnOpplysning(skalBrukeVerneplikt).kilde !is Saksbehandlerkilde
        }
}
