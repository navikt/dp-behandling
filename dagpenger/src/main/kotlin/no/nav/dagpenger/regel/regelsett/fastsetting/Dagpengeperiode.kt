package no.nav.dagpenger.regel.regelsett.fastsetting

import no.nav.dagpenger.opplysning.Forbrukstype
import no.nav.dagpenger.opplysning.KvoteDefinisjon
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.aldriSynlig
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.beløp
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.boolsk
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.desimaltall
import no.nav.dagpenger.opplysning.Opplysningstype.Companion.heltall
import no.nav.dagpenger.opplysning.Saksbehandlerkilde
import no.nav.dagpenger.opplysning.Tildelingsgrunnlag
import no.nav.dagpenger.opplysning.dsl.fastsettelse
import no.nav.dagpenger.opplysning.folketrygden
import no.nav.dagpenger.opplysning.regel.divisjon
import no.nav.dagpenger.opplysning.regel.hvisSannMedResultat
import no.nav.dagpenger.opplysning.regel.høyesteAv
import no.nav.dagpenger.opplysning.regel.multiplikasjon
import no.nav.dagpenger.opplysning.regel.oppslag
import no.nav.dagpenger.opplysning.regel.størreEnnEllerLik
import no.nav.dagpenger.opplysning.verdier.enhet.Enhet
import no.nav.dagpenger.regel.OpplysningsTyper.AntallStønadsukerId
import no.nav.dagpenger.regel.OpplysningsTyper.DagerIUkaId
import no.nav.dagpenger.regel.OpplysningsTyper.DivisiorId
import no.nav.dagpenger.regel.OpplysningsTyper.GjenståendeStønadsdagerId
import no.nav.dagpenger.regel.OpplysningsTyper.IngenOrdinærPeriodeId
import no.nav.dagpenger.regel.OpplysningsTyper.InntektSnittSiste36Id
import no.nav.dagpenger.regel.OpplysningsTyper.KortPeriodeId
import no.nav.dagpenger.regel.OpplysningsTyper.LangPeriodeId
import no.nav.dagpenger.regel.OpplysningsTyper.OrdinærPeriodeId
import no.nav.dagpenger.regel.OpplysningsTyper.Overterskel12Id
import no.nav.dagpenger.regel.OpplysningsTyper.Overterskel36Id
import no.nav.dagpenger.regel.OpplysningsTyper.PeriodeFraMinsteinntektId
import no.nav.dagpenger.regel.OpplysningsTyper.Stønadsuker12Id
import no.nav.dagpenger.regel.OpplysningsTyper.Stønadsuker36Id
import no.nav.dagpenger.regel.OpplysningsTyper.Terskel12Id
import no.nav.dagpenger.regel.OpplysningsTyper.Terskel36Id
import no.nav.dagpenger.regel.OpplysningsTyper.TerskelFaktor12Id
import no.nav.dagpenger.regel.OpplysningsTyper.TerskelFaktor36Id
import no.nav.dagpenger.regel.Porter
import no.nav.dagpenger.regel.oppfyllerKravetTilMinsteinntektEllerVerneplikt
import no.nav.dagpenger.regel.regelsett.beregning.Beregning
import no.nav.dagpenger.regel.regelsett.fastsetting.Dagpengegrunnlag.antallÅrI36Måneder
import no.nav.dagpenger.regel.regelsett.fastsetting.VernepliktFastsetting.vernepliktPeriode
import no.nav.dagpenger.regel.regelsett.vilkår.HarDagpengeperiode.harDagpengerIgjen
import no.nav.dagpenger.regel.regelsett.vilkår.Minsteinntekt
import no.nav.dagpenger.regel.regelsett.vilkår.Søknadstidspunkt.prøvingsdato
import no.nav.dagpenger.regel.regelsett.vilkår.Verneplikt.skalBrukeVerneplikt

object Dagpengeperiode {
    val dagerIUka = heltall(DagerIUkaId, "Antall dager som skal regnes med i hver uke", synlig = aldriSynlig, enhet = Enhet.Dager)

    private val kortPeriode = heltall(KortPeriodeId, "Kort dagpengeperiode", synlig = aldriSynlig, enhet = Enhet.Uker)
    private val langPeriode = heltall(LangPeriodeId, "Lang dagpengeperiode", synlig = aldriSynlig, enhet = Enhet.Uker)
    private val terskelFaktor12 = desimaltall(TerskelFaktor12Id, "Terskelfaktor for 12 måneder", synlig = aldriSynlig, enhet = Enhet.G)
    private val terskelFaktor36 = desimaltall(TerskelFaktor36Id, "Terskelfaktor for 36 måneder", synlig = aldriSynlig, enhet = Enhet.G)

    // Denne er ikke lenger i bruk, men må være igjen for å fortsette å være skjult i saksbehandlingsløsningen
    private val divisor = desimaltall(DivisiorId, "Divisior", synlig = aldriSynlig)

    private val grunnbeløp = Minsteinntekt.grunnbeløp
    private val terskel12 = beløp(Terskel12Id, "Terskel for 12 måneder", synlig = aldriSynlig)
    private val terskel36 = beløp(Terskel36Id, "Terskel for 36 måneder", synlig = aldriSynlig)
    private val inntektSnittSiste36 = beløp(InntektSnittSiste36Id, "Snittinntekt siste 36 måneder", synlig = aldriSynlig)

    private val inntektSiste12 = Minsteinntekt.inntekt12
    private val inntektSiste36 = Minsteinntekt.inntekt36

    private val stønadsuker12 = heltall(Stønadsuker12Id, "Stønadsuker ved siste 12 måneder", synlig = aldriSynlig, enhet = Enhet.Uker)
    private val stønadsuker36 = heltall(Stønadsuker36Id, "Stønadsuker ved siste 36 måneder", synlig = aldriSynlig, enhet = Enhet.Uker)

    private val overterskel12 = boolsk(Overterskel12Id, "Over terskel for 12 måneder", synlig = aldriSynlig)
    private val overterskel36 = boolsk(Overterskel36Id, "Over terskel for 36 måneder", synlig = aldriSynlig)

    val antallStønadsuker = heltall(AntallStønadsukerId, "Antall stønadsuker", synlig = aldriSynlig, enhet = Enhet.Uker)
    val antallStønadsdager = heltall(GjenståendeStønadsdagerId, "Antall stønadsdager", synlig = aldriSynlig, enhet = Enhet.Dager)
    private val ingenOrdinærPeriode =
        heltall(
            IngenOrdinærPeriodeId,
            "Stønadsuker når kravet til minste arbeidsinntekt ikke er oppfylt",
            synlig = aldriSynlig,
            enhet = Enhet.Uker,
        )

    val periodeFraMinsteinntekt =
        heltall(
            PeriodeFraMinsteinntektId,
            "Stønadsuker basert på minsteinntekt",
            synlig = aldriSynlig,
            enhet = Enhet.Uker,
        )

    val ordinærPeriode = heltall(OrdinærPeriodeId, "Antall stønadsuker (stønadsperiode)", enhet = Enhet.Uker)

    val regelsett =
        fastsettelse(
            folketrygden.hjemmel(4, 15, "Antall stønadsuker (stønadsperiode)", "Periode"),
        ) {
            forutsetter(Porter.kravPåDagpenger)
            // Skal bare vurderes første gang, men må kunne revurderes ved omgjøring.
            // Løses med at det er mulig å "oppfriske" med sletting av opplysninger
            skalRevurderes {
                val valgtAvSaksbehandler = it.kunEgne.finnNullableOpplysning(skalBrukeVerneplikt)?.kilde is Saksbehandlerkilde
                it.mangler(periodeFraMinsteinntekt) || it.mangler(ordinærPeriode) || it.mangler(antallStønadsdager) || valgtAvSaksbehandler
            }

            regel(kortPeriode) { oppslag(prøvingsdato) { 52 } }
            regel(langPeriode) { oppslag(prøvingsdato) { 104 } }
            regel(terskelFaktor12) { oppslag(prøvingsdato) { 2.0 } }
            regel(terskelFaktor36) { oppslag(prøvingsdato) { 2.0 } }
            regel(terskel12) { multiplikasjon(grunnbeløp, terskelFaktor12) }
            regel(terskel36) { multiplikasjon(grunnbeløp, terskelFaktor36) }
            regel(inntektSnittSiste36) { divisjon(inntektSiste36, antallÅrI36Måneder) }

            regel(overterskel12) { størreEnnEllerLik(inntektSiste12, terskel12) }
            regel(overterskel36) { størreEnnEllerLik(inntektSnittSiste36, terskel36) }

            regel(stønadsuker12) { hvisSannMedResultat(overterskel12, langPeriode, kortPeriode) }
            regel(stønadsuker36) { hvisSannMedResultat(overterskel36, langPeriode, kortPeriode) }

            regel(antallStønadsuker) { høyesteAv(stønadsuker12, stønadsuker36) }

            regel(ingenOrdinærPeriode) { oppslag(prøvingsdato) { 0 } }

            regel(periodeFraMinsteinntekt) { hvisSannMedResultat(Minsteinntekt.minsteinntekt, antallStønadsuker, ingenOrdinærPeriode) }
            regel(ordinærPeriode) { hvisSannMedResultat(skalBrukeVerneplikt, vernepliktPeriode, periodeFraMinsteinntekt) }

            regel(dagerIUka) { oppslag(prøvingsdato) { 5 } }
            regel(antallStønadsdager) { multiplikasjon(ordinærPeriode, dagerIUka) }

            ønsketResultat(periodeFraMinsteinntekt, ordinærPeriode, antallStønadsdager)

            kvote(
                KvoteDefinisjon(
                    hjemmel = hjemmel,
                    forbrukstype = Forbrukstype.Rettighet,
                    tildelingsgrunnlag = Tildelingsgrunnlag(antallStønadsdager),
                    tellesNår = Beregning.forbruk,
                    forbruksteller = Beregning.forbrukt,
                    gjenstående = Beregning.gjenståendeDager,
                    sisteForbruk = Beregning.sisteForbruksdag,
                    sisteGjenstående = Beregning.sisteGjenståendeDager,
                    utløsendeBetingelse = harDagpengerIgjen,
                ),
            )

            påvirkerResultat { oppfyllerKravetTilMinsteinntektEllerVerneplikt(it) }
        }
}
