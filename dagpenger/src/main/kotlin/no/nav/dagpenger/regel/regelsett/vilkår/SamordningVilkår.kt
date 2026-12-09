package no.nav.dagpenger.regel.regelsett.vilkår

import no.nav.dagpenger.opplysning.Opplysningssjekk
import no.nav.dagpenger.opplysning.Opplysningstype
import no.nav.dagpenger.opplysning.OverlappStrategi
import no.nav.dagpenger.opplysning.dsl.vilkår
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.GyldighetsperiodeStrategi.Companion.bareFraOgMed
import no.nav.dagpenger.opplysning.regel.enAv
import no.nav.dagpenger.opplysning.regel.størreEnnEllerLik
import no.nav.dagpenger.regel.OpplysningsTyper.samordnetDagsatsErNegativEller0Id
import no.nav.dagpenger.regel.OpplysningsTyper.sumAndreYtelserId
import no.nav.dagpenger.regel.OpplysningsTyper.utfallEtterSamordningId
import no.nav.dagpenger.regel.Porter
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse.dagsatsEtterNittiProsent
import no.nav.dagpenger.regel.regelsett.fastsetting.DagpengenesStørrelse.harBarnetillegg
import no.nav.dagpenger.regel.regelsett.fastsetting.Samordning.skalSamordnes

private val visesHvisSamordning: Opplysningssjekk = { opplysninger -> opplysninger.finnAlle(skalSamordnes).any { it.verdi } }

/**
 * § 4-25.Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon
 */
object SamordningVilkår {
    private val sumAndreYtelser =
        Opplysningstype.beløp(
            sumAndreYtelserId,
            "Sum andre ytelser",
            synlig = visesHvisSamordning,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )

    private val kanUtbetale =
        Opplysningstype.boolsk(
            samordnetDagsatsErNegativEller0Id,
            "Samordnet dagsats er større enn 0",
            synlig = visesHvisSamordning,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
        )
    val utfallEtterSamordning =
        Opplysningstype.boolsk(
            utfallEtterSamordningId,
            "Utfall etter samordning",
            synlig = visesHvisSamordning,
            overlappStrategi = OverlappStrategi.BEVAR_HØYRE,
            gyldighetsperiode = bareFraOgMed(),
        )

    // Fulle dagpenger minus en/flere av reduserte ytelsene man mottar per samme dag (regnestykket)
    // avrundetDagsUtenBarnetillegg - sykepenger - pleiepenger - omsorgspenger - opplæringspenger - uføre - foreldrepenger - svangerskapspenger

    val regelsett by lazy {
        vilkår(
            folketrygden.hjemmel(
                kapittel = 4,
                paragraf = 25,
                tittel = "Samordning med reduserte ytelser fra folketrygden, eller redusert avtalefestet pensjon",
                kortnavn = "Samordning reduserte ytelser",
            ),
        ) {
            forutsetter(Porter.kravPåDagpenger)

            regel(kanUtbetale) { størreEnnEllerLik(dagsatsEtterNittiProsent, sumAndreYtelser) }

            utfall(utfallEtterSamordning) { enAv(kanUtbetale, harBarnetillegg) }

            påvirkerResultat { opplysninger ->
                opplysninger.har(utfallEtterSamordning)
            }
        }
    }
}
